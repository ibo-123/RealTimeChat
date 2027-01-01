package com.chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Day 2/Day 3 chat server.
 * Accepts many TCP clients on port 5000 and handles each client on its own thread.
 * Browser users reach this same server through WebSocketBridge.
 */
public class ChatServer {

    private static final int PORT = 5000;

    // Thread-safe list of currently connected clients
    private final List<ClientHandler> connectedClients = new CopyOnWriteArrayList<>();
    private final AtomicInteger clientCounter = new AtomicInteger(1);

    public static void main(String[] args) {
        ChatServer chatServer = new ChatServer();
        chatServer.start();
    }

    /**
     * Start listening and keep accepting new clients until the server is stopped.
     */
    public void start() {
        ServerSocket serverSocket = null;

        try {
            serverSocket = new ServerSocket(PORT);
            System.out.println("Chat server started on port " + PORT);
            System.out.println("Waiting for clients to connect...");

            // Keep running so new clients can join even after others disconnect
            while (true) {
                Socket clientSocket = serverSocket.accept();
                String clientName = "Client-" + clientCounter.getAndIncrement();

                System.out.println(clientName + " connected: "
                        + clientSocket.getInetAddress().getHostAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket, this, clientName);

                // Each client is handled independently on a separate thread
                Thread clientThread = new Thread(clientHandler);
                clientThread.start();
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        } finally {
            closeServerSocket(serverSocket);
        }
    }

    /**
     * Add a client after its streams are ready to receive messages.
     */
    public void addClient(ClientHandler clientHandler) {
        connectedClients.add(clientHandler);
        System.out.println("Active clients: " + connectedClients.size());
        broadcastUserList();
    }

    /**
     * Send a message to every connected client except the sender.
     */
    public void broadcast(String message, ClientHandler sender) {
        System.out.println("Broadcast: " + message);

        for (ClientHandler client : connectedClients) {
            if (client != sender) {
                client.sendMessage(message);
            }
        }
    }

    /**
     * Send the current list of usernames to every connected client.
     * The browser uses this list for the sidebar.
     */
    public void broadcastUserList() {
        StringBuilder names = new StringBuilder();

        for (ClientHandler client : connectedClients) {
            if (names.length() > 0) {
                names.append(",");
            }
            names.append(client.getClientName());
        }

        String userListMessage = "Server: USERS " + names;
        System.out.println(userListMessage);

        for (ClientHandler client : connectedClients) {
            client.sendMessage(userListMessage);
        }
    }

    /**
     * Remove a client after it disconnects so the list stays accurate.
     */
    public void removeClient(ClientHandler clientHandler) {
        connectedClients.remove(clientHandler);
        broadcast("Server: " + clientHandler.getClientName() + " left the chat.", clientHandler);
        broadcastUserList();
        System.out.println("Active clients: " + connectedClients.size());
    }

    private void closeServerSocket(ServerSocket serverSocket) {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            System.out.println("Server socket closed.");
        } catch (IOException e) {
            System.out.println("Error while closing server socket: " + e.getMessage());
        }
    }
}
