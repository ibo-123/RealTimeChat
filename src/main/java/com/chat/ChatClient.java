package com.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Day 1 chat client.
 * Connects to localhost on port 5000 and exchanges text messages with the server.
 */
public class ChatClient {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    public static void main(String[] args) {
        Socket socket = null;
        BufferedReader reader = null;
        PrintWriter writer = null;
        Scanner scanner = null;

        try {
            // Open a TCP connection to the server
            socket = new Socket(HOST, PORT);
            System.out.println("Connected to chat server at " + HOST + ":" + PORT);
            System.out.println("Type a message and press Enter. Type /quit to exit.");

            // Set up text streams for sending and receiving messages
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
            scanner = new Scanner(System.in);

            while (true) {
                System.out.print("You: ");
                if (!scanner.hasNextLine()) {
                    // User closed the input (for example Ctrl+D)
                    writer.println("/quit");
                    String goodbye = reader.readLine();
                    if (goodbye != null) {
                        System.out.println(goodbye);
                    }
                    break;
                }

                String userMessage = scanner.nextLine();

                // Send the typed message to the server
                writer.println(userMessage);

                // Wait for the server's response
                String serverResponse = reader.readLine();
                if (serverResponse == null) {
                    System.out.println("Server closed the connection.");
                    break;
                }
                System.out.println(serverResponse);

                // Exit after /quit has been sent and the server has replied
                if (userMessage.equalsIgnoreCase("/quit")) {
                    System.out.println("Disconnected from the server.");
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("Client error: Could not connect or communicate with the server.");
            System.out.println("Make sure the server is running on port " + PORT + ".");
            System.out.println("Details: " + e.getMessage());
        } catch (NoSuchElementException e) {
            System.out.println("Input closed. Disconnecting...");
        } finally {
            closeResources(scanner, reader, writer, socket);
        }
    }

    /**
     * Close streams and the socket so the connection is released.
     */
    private static void closeResources(Scanner scanner, BufferedReader reader,
                                       PrintWriter writer, Socket socket) {
        try {
            if (scanner != null) {
                scanner.close();
            }
            if (reader != null) {
                reader.close();
            }
            if (writer != null) {
                writer.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            System.out.println("Client resources closed.");
        } catch (IOException e) {
            System.out.println("Error while closing client resources: " + e.getMessage());
        }
    }
}
