package com.chat;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Day 3 WebSocket bridge.
 * Browser users connect here. The bridge then joins the existing TCP chat server
 * as a normal Socket client, so all users share the same ChatServer.
 */
public class WebSocketBridge extends WebSocketServer {

    private static final int WEBSOCKET_PORT = 8887;
    private static final String TCP_HOST = "localhost";
    private static final int TCP_PORT = 5000;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final Gson gson = new Gson();
    // Track each browser connection's TCP session so disconnect cleanup is reliable
    private final Map<WebSocket, TcpSession> sessions = new ConcurrentHashMap<>();

    public WebSocketBridge(int port) {
        super(new InetSocketAddress(port));
    }

    public static void main(String[] args) {
        WebSocketBridge bridge = new WebSocketBridge(WEBSOCKET_PORT);
        bridge.setReuseAddr(true);
        bridge.start();
        System.out.println("WebSocket bridge started on port " + WEBSOCKET_PORT);
        System.out.println("Browser clients should connect to ws://localhost:" + WEBSOCKET_PORT);
        System.out.println("Make sure ChatServer is already running on port " + TCP_PORT);
    }

    @Override
    public void onOpen(WebSocket connection, ClientHandshake handshake) {
        System.out.println("Browser connected: " + connection.getRemoteSocketAddress());
        sendJson(connection, createMessage("status", "Bridge", "Connected to WebSocket bridge."));
    }

    @Override
    public void onMessage(WebSocket connection, String jsonText) {
        try {
            ChatPacket packet = gson.fromJson(jsonText, ChatPacket.class);
            if (packet == null || packet.type == null) {
                sendJson(connection, createMessage("error", "Bridge", "Invalid message format."));
                return;
            }

            if ("join".equals(packet.type)) {
                joinChat(connection, packet.username);
            } else if ("message".equals(packet.type)) {
                sendChatMessage(connection, packet.text);
            } else if ("leave".equals(packet.type)) {
                leaveChat(connection);
            } else {
                sendJson(connection, createMessage("error", "Bridge", "Unknown message type."));
            }
        } catch (JsonSyntaxException e) {
            sendJson(connection, createMessage("error", "Bridge", "Could not read JSON message."));
        }
    }

    @Override
    public void onClose(WebSocket connection, int code, String reason, boolean remote) {
        System.out.println("Browser disconnected: " + connection.getRemoteSocketAddress());
        closeTcpSession(connection);
    }

    @Override
    public void onError(WebSocket connection, Exception exception) {
        System.out.println("WebSocket error: " + exception.getMessage());
        if (connection != null) {
            closeTcpSession(connection);
        }
    }

    @Override
    public void onStart() {
        System.out.println("WebSocket bridge is ready.");
    }

    /**
     * Join the TCP chat server on behalf of one browser user.
     */
    private void joinChat(WebSocket connection, String username) {
        if (username == null || username.trim().isEmpty()) {
            sendJson(connection, createMessage("error", "Bridge", "Username cannot be empty."));
            return;
        }

        if (sessions.containsKey(connection)) {
            sendJson(connection, createMessage("error", "Bridge", "Already joined the chat."));
            return;
        }

        String safeUsername = username.trim();
        Socket tcpSocket = null;
        BufferedReader tcpReader = null;
        PrintWriter tcpWriter = null;

        try {
            // Connect to the existing TCP chat server as a normal client
            tcpSocket = new Socket(TCP_HOST, TCP_PORT);
            tcpReader = new BufferedReader(new InputStreamReader(tcpSocket.getInputStream()));
            tcpWriter = new PrintWriter(tcpSocket.getOutputStream(), true);

            TcpSession session = new TcpSession(tcpSocket, tcpReader, tcpWriter, safeUsername);
            sessions.put(connection, session);
            connection.setAttachment(session);

            // Ask the TCP server to use the browser username
            tcpWriter.println("/name " + safeUsername);

            // Read TCP messages on a background thread and forward them to the browser
            Thread readerThread = new Thread(() -> forwardTcpMessages(connection, session));
            session.readerThread = readerThread;
            readerThread.start();

            System.out.println("Browser user joined TCP chat as " + safeUsername);
        } catch (IOException e) {
            closeQuietly(tcpReader, tcpWriter, tcpSocket);
            sendJson(connection, createMessage("error", "Bridge",
                    "Could not connect to the TCP chat server on port " + TCP_PORT + "."));
            System.out.println("Bridge could not reach ChatServer: " + e.getMessage());
        }
    }

    /**
     * Forward a browser chat message to the TCP server.
     */
    private void sendChatMessage(WebSocket connection, String text) {
        TcpSession session = sessions.get(connection);
        if (session == null) {
            sendJson(connection, createMessage("error", "Bridge", "Join the chat before sending messages."));
            return;
        }

        if (text == null || text.trim().isEmpty()) {
            sendJson(connection, createMessage("error", "Bridge", "Empty messages are not allowed."));
            return;
        }

        session.tcpWriter.println(text.trim());
    }

    private void leaveChat(WebSocket connection) {
        TcpSession session = sessions.get(connection);
        if (session != null) {
            session.tcpWriter.println("/quit");
        }
        closeTcpSession(connection);
        sendJson(connection, createMessage("status", "Bridge", "You left the chat."));
    }

    /**
     * Read plain TCP lines from ChatServer and convert them to JSON for the browser.
     */
    private void forwardTcpMessages(WebSocket connection, TcpSession session) {
        try {
            String tcpLine;
            while ((tcpLine = session.tcpReader.readLine()) != null) {
                ChatPacket packet = convertTcpLine(tcpLine, session.username);
                if (packet != null && connection.isOpen()) {
                    sendJson(connection, packet);
                }
            }
        } catch (IOException e) {
            System.out.println("TCP reader stopped for " + session.username + ": " + e.getMessage());
        } finally {
            if (connection.isOpen()) {
                sendJson(connection, createMessage("status", "Bridge", "Disconnected from chat server."));
            }
        }
    }

    /**
     * Translate the existing TCP text protocol into the browser JSON format.
     */
    private ChatPacket convertTcpLine(String tcpLine, String currentUsername) {
        if (tcpLine.startsWith("Server: USERS ")) {
            ChatPacket packet = createMessage("users", "Server", "");
            packet.users = parseUserList(tcpLine.substring("Server: USERS ".length()));
            return packet;
        }

        if (tcpLine.startsWith("Server: Welcome ")) {
            return createMessage("system", "Server", tcpLine.substring("Server: ".length()));
        }

        if (tcpLine.startsWith("Server: ")) {
            return createMessage("system", "Server", tcpLine.substring("Server: ".length()));
        }

        int separatorIndex = tcpLine.indexOf(": ");
        if (separatorIndex > 0) {
            String sender = tcpLine.substring(0, separatorIndex);
            String text = tcpLine.substring(separatorIndex + 2);
            ChatPacket packet = createMessage("chat", sender, text);
            packet.ownMessage = sender.equals(currentUsername);
            return packet;
        }

        return createMessage("system", "Server", tcpLine);
    }

    private List<String> parseUserList(String userListText) {
        List<String> users = new ArrayList<>();
        if (userListText == null || userListText.isBlank()) {
            return users;
        }

        String[] names = userListText.split(",");
        for (String name : names) {
            String trimmedName = name.trim();
            if (!trimmedName.isEmpty()) {
                users.add(trimmedName);
            }
        }
        return users;
    }

    private ChatPacket createMessage(String type, String username, String text) {
        ChatPacket packet = new ChatPacket();
        packet.type = type;
        packet.username = username;
        packet.text = text;
        packet.timestamp = LocalTime.now().format(TIME_FORMAT);
        return packet;
    }

    private void sendJson(WebSocket connection, ChatPacket packet) {
        connection.send(gson.toJson(packet));
    }

    private void closeTcpSession(WebSocket connection) {
        TcpSession session = sessions.remove(connection);
        if (session == null) {
            return;
        }

        connection.setAttachment(null);

        // Tell the TCP server this browser user is leaving, then close the socket
        try {
            session.tcpWriter.println("/quit");
        } catch (Exception ignored) {
            // The TCP connection may already be closed
        }

        closeQuietly(session.tcpReader, session.tcpWriter, session.tcpSocket);
    }

    private void closeQuietly(BufferedReader reader, PrintWriter writer, Socket socket) {
        // Close the socket first so a blocked readLine() can finish
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
            // Closing is best-effort during disconnect
        }

        if (writer != null) {
            writer.close();
        }

        try {
            if (reader != null) {
                reader.close();
            }
        } catch (IOException ignored) {
            // Closing is best-effort during disconnect
        }
    }

    /**
     * Holds the TCP connection that represents one browser user.
     */
    private static class TcpSession {
        private final Socket tcpSocket;
        private final BufferedReader tcpReader;
        private final PrintWriter tcpWriter;
        private final String username;
        private Thread readerThread;

        private TcpSession(Socket tcpSocket, BufferedReader tcpReader, PrintWriter tcpWriter, String username) {
            this.tcpSocket = tcpSocket;
            this.tcpReader = tcpReader;
            this.tcpWriter = tcpWriter;
            this.username = username;
        }
    }

    /**
     * Simple JSON structure shared with the browser.
     */
    private static class ChatPacket {
        private String type;
        private String username;
        private String text;
        private String timestamp;
        private List<String> users;
        private boolean ownMessage;
    }
}
