package com.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Handles one connected client on its own thread.
 * Reads messages from that client and asks the server to share them.
 */
public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final ChatServer chatServer;
    private final String clientName;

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

            // Register only after this client can receive messages
            chatServer.addClient(this);
            registered = true;
            sendMessage("Server: Welcome " + clientName + ". Type a message, or /quit to exit.");
            chatServer.broadcast("Server: " + clientName + " joined the chat.", this);

            String clientMessage;
            // Keep reading until this client disconnects
            while ((clientMessage = reader.readLine()) != null) {
                System.out.println(clientName + ": " + clientMessage);

                if (clientMessage.equalsIgnoreCase("/quit")) {
                    sendMessage("Server: Goodbye. You have been disconnected.");
                    System.out.println(clientName + " requested to quit.");
                    break;
                }

                // Share the message with every other connected client
                chatServer.broadcast(clientName + ": " + clientMessage, this);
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
