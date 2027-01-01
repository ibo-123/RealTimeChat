package com.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;

/**
 * Handles one connected client on its own thread.
 * Reads messages from that client and asks the server to share them.
 * Browser users appear here as normal TCP clients through WebSocketBridge.
 */
public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final ChatServer chatServer;
    private String clientName;

    private BufferedReader reader;
    private PrintWriter writer;
    private boolean registered;

    public ClientHandler(Socket clientSocket, ChatServer chatServer, String clientName) {
        this.clientSocket = clientSocket;
        this.chatServer = chatServer;
        this.clientName = clientName;
    }

    public String getClientName() {
        return clientName;
    }

    /**
     * Send one text line to this client.
     * synchronized so two threads cannot write to the same client at once.
     */
    public synchronized void sendMessage(String message) {
        if (writer != null) {
            writer.println(message);
        }
    }

    @Override
    public void run() {
        try {
            // Open text streams for this client's socket
            reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            writer = new PrintWriter(clientSocket.getOutputStream(), true);

            // Browser users send /name quickly after connecting.
            // Terminal clients usually send nothing yet, so a short timeout keeps Day 2 behavior.
            String firstMessage = readOptionalFirstMessage();
            if (isNameCommand(firstMessage)) {
                applyUsername(firstMessage);
                firstMessage = null;
            }

            // Register only after this client can receive messages
            chatServer.addClient(this);
            registered = true;
            sendMessage("Server: Welcome " + clientName + ". Type a message, or /quit to exit.");
            chatServer.broadcast("Server: " + clientName + " joined the chat.", this);

            if (firstMessage != null) {
                handleClientMessage(firstMessage);
            }

            String clientMessage;
            // Keep reading until this client disconnects
            while ((clientMessage = reader.readLine()) != null) {
                if (!handleClientMessage(clientMessage)) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println(clientName + " connection error: " + e.getMessage());
        } finally {
            // Always remove the client and close resources, even after errors
            if (registered) {
                chatServer.removeClient(this);
            }
            closeResources();
            System.out.println(clientName + " disconnected.");
        }
    }

    /**
     * Handle one message from this client.
     * Returns false when the client asked to quit.
     */
    private boolean handleClientMessage(String clientMessage) {
        System.out.println(clientName + ": " + clientMessage);

        if (clientMessage.equalsIgnoreCase("/quit")) {
            sendMessage("Server: Goodbye. You have been disconnected.");
            System.out.println(clientName + " requested to quit.");
            return false;
        }

        if (isNameCommand(clientMessage)) {
            String oldName = clientName;
            applyUsername(clientMessage);
            if (!oldName.equals(clientName)) {
                chatServer.broadcast("Server: " + oldName + " is now known as " + clientName + ".", this);
                chatServer.broadcastUserList();
            }
            return true;
        }

        // Share the message with every other connected client
        chatServer.broadcast(clientName + ": " + clientMessage, this);
        return true;
    }

    /**
     * Wait briefly for an optional /name command from a browser user.
     */
    private String readOptionalFirstMessage() throws IOException {
        try {
            clientSocket.setSoTimeout(700);
            return reader.readLine();
        } catch (SocketTimeoutException e) {
            return null;
        } finally {
            clientSocket.setSoTimeout(0);
        }
    }

    private boolean isNameCommand(String message) {
        return message != null && message.regionMatches(true, 0, "/name ", 0, 6);
    }

    /**
     * Store a safe username sent by the WebSocket bridge.
     */
    private void applyUsername(String nameCommand) {
        String requestedName = nameCommand.substring(6).trim();
        requestedName = requestedName.replace(",", "").replace(":", "");

        if (!requestedName.isEmpty()) {
            if (requestedName.length() > 20) {
                requestedName = requestedName.substring(0, 20);
            }
            clientName = requestedName;
        }
    }

    /**
     * Close this client's streams and socket.
     */
    private void closeResources() {
        try {
            if (reader != null) {
                reader.close();
            }
            if (writer != null) {
                writer.close();
            }
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            System.out.println("Error while closing " + clientName + " resources: " + e.getMessage());
        }
    }
}
