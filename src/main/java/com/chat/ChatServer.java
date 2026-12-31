package com.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Day 1 chat server.
 * Listens for one TCP client on port 5000 and exchanges text messages.
 */
public class ChatServer {

    private static final int PORT = 5000;

    public static void main(String[] args) {
        ServerSocket serverSocket = null;
        Socket clientSocket = null;
        BufferedReader reader = null;
        PrintWriter writer = null;

        try {
            // Create a server socket that listens on the chosen port
            serverSocket = new ServerSocket(PORT);
            System.out.println("Chat server started on port " + PORT);
            System.out.println("Waiting for a client to connect...");

            // accept() blocks until a client connects, then returns that client's socket
            clientSocket = serverSocket.accept();
            System.out.println("Client connected: " + clientSocket.getInetAddress().getHostAddress());

            // Set up text streams for receiving and sending messages
            reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            writer = new PrintWriter(clientSocket.getOutputStream(), true);

            String clientMessage;
            // Keep reading until the client disconnects (readLine() returns null)
            while ((clientMessage = reader.readLine()) != null) {
                System.out.println("Client: " + clientMessage);

                if (clientMessage.equalsIgnoreCase("/quit")) {
                    writer.println("Server: Goodbye. You have been disconnected.");
                    System.out.println("Client requested to quit.");
                    break;
                }

                // Send a response back to the client
                writer.println("Server received: " + clientMessage);
            }

            System.out.println("Client disconnected.");
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        } finally {
            closeResources(reader, writer, clientSocket, serverSocket);
        }
    }

    /**
     * Close streams and sockets so the port and connection are released.
     */
    private static void closeResources(BufferedReader reader, PrintWriter writer,
                                       Socket clientSocket, ServerSocket serverSocket) {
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
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            System.out.println("Server resources closed.");
        } catch (IOException e) {
            System.out.println("Error while closing server resources: " + e.getMessage());
        }
    }
}
