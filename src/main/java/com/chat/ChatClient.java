package com.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Day 2 gggggchat client.
 * Connects to localhost on port 5000.
 * One thread reads server messages while the main thread sends user input.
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
            socket = new Socket(HOST, PORT);
            System.out.println("Connected to chat server at " + HOST + ":" + PORT);
            System.out.println("Type a message and press Enter. Type /quit to exit.");

            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
            scanner = new Scanner(System.in);

            // Read incoming messages on a separate thread so the user can keep typing
            BufferedReader serverReader = reader;
            Thread receiverThread = new Thread(() -> receiveMessages(serverReader));
            receiverThread.start();

            while (true) {
                System.out.print("You: ");
                if (!scanner.hasNextLine()) {
                    writer.println("/quit");
                    break;
                }

                String userMessage = scanner.nextLine();
                writer.println(userMessage);

                if (userMessage.equalsIgnoreCase("/quit")) {
                    break;
                }
            }

            // Give the receiver a moment to print the goodbye message
            receiverThread.join(1000);
            System.out.println("Disconnected from the server.");
        } catch (IOException e) {
            System.out.println("Client error: Could not connect or communicate with the server.");
            System.out.println("Make sure the server is running on port " + PORT + ".");
            System.out.println("Details: " + e.getMessage());
        } catch (NoSuchElementException e) {
            System.out.println("Input closed. Disconnecting...");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Client interrupted. Disconnecting...");
        } finally {
            closeResources(scanner, reader, writer, socket);
        }
    }

    /**
     * Continuously print messages received from the server.
     */
    private static void receiveMessages(BufferedReader reader) {
        try {
            String serverMessage;
            while ((serverMessage = reader.readLine()) != null) {
                // The browser sidebar uses this list; terminal users do not need it
                if (serverMessage.startsWith("Server: USERS ")) {
                    continue;
                }
                System.out.println();
                System.out.println(serverMessage);
                System.out.print("You: ");
            }
        } catch (IOException e) {
            System.out.println();
            System.out.println("Connection to the server was closed.");
        }
    }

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
