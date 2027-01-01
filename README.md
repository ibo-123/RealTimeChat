# Real-Time Chat Application

A university project that builds a chat application with Java socket programming.

**Day 1** implemented a simple TCP client-server program for one client.  
**Day 2** adds multithreading so several clients can connect at the same time. Each client is handled by its own thread, and messages are shared with the other connected clients.

## Technologies used

- Java JDK 17
- Maven 3.6.3
- Java standard library networking and concurrency:
  - `ServerSocket`
  - `Socket`
  - `BufferedReader`
  - `InputStreamReader`
  - `PrintWriter`
  - `Scanner`
  - `Thread` / `Runnable`
  - `CopyOnWriteArrayList`

No extra Maven dependencies are required.

## Project structure

```text
RealTimeChat/
├── pom.xml
├── README.md
├── frontend/                 # reserved for later days
├── screenshots/              # reserved for later days
└── src/
    └── main/
        └── java/
            └── com/
                └── chat/
                    ├── ChatServer.java
                    ├── ChatClient.java
                    └── ClientHandler.java
```

| File | Role |
| --- | --- |
| `ChatServer.java` | Listens on port 5000, accepts many clients, and keeps a thread-safe list of connections |
| `ClientHandler.java` | Handles one client on a separate thread: reads messages, sends replies, and cleans up on disconnect |
| `ChatClient.java` | Connects to `localhost:5000`, sends typed messages, and prints incoming messages on a receiver thread |

## Day 2 architecture

1. `ChatServer` waits on `ServerSocket.accept()`.
2. When a client connects, the server creates a `ClientHandler` and starts a new `Thread`.
3. The accept loop immediately waits for the next client, so several clients can stay connected together.
4. Connected clients are stored in a `CopyOnWriteArrayList`, which is safe to update from many threads.
5. When a client sends a message, that client's handler broadcasts it to the other clients.
6. When a client types `/quit` or disconnects, only that handler is removed. The server keeps running.

## Compilation

From the project root (`RealTimeChat`):

```bash
mvn compile
```

This compiles the Java sources into `target/classes`.

## Server execution

Start the server first, in its own terminal:

```bash
java -cp target/classes com.chat.ChatServer
```

You should see:

```text
Chat server started on port 5000
Waiting for clients to connect...
```

Keep this terminal open. The server continues running when a client disconnects.

## Client execution

Open a new terminal for each client. From the same project root:

```bash
java -cp target/classes com.chat.ChatClient
```

You can start at least five clients this way. Example with two clients:

Client 1:

```text
You: Hello everyone
```

Client 2:

```text
Client-1: Hello everyone
```

Type `/quit` to disconnect one client:

```text
You: /quit
Server: Goodbye. You have been disconnected.
Disconnected from the server.
```

The other clients stay connected, and a new client can join afterwards.

## Notes for Day 2

- The server supports multiple simultaneous clients. Day 2 testing uses at least five.
- Each client has its own handler thread.
- One client leaving does not stop the server.
- WebSocket, HTML, CSS, and JavaScript are planned for later days.
