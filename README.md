# Real-Time Chat Application

A university project that builds a chat application with Java socket programming.

**Day 1** implements a simple TCP client-server program. One client connects to the server, sends messages, and receives responses. Later days will add features such as multiple clients and a web interface.

## Technologies used

- Java JDK 17
- Maven 3.6.3
- Java standard library networking:
  - `ServerSocket`
  - `Socket`
  - `BufferedReader`
  - `InputStreamReader`
  - `PrintWriter`
  - `Scanner`

No extra Maven dependencies are required for Day 1.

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
                    └── ChatClient.java
```

| File | Role |
| --- | --- |
| `ChatServer.java` | Listens on port 5000, accepts one client, receives messages, and sends responses |
| `ChatClient.java` | Connects to `localhost:5000`, lets the user type messages, and prints server replies |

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
Waiting for a client to connect...
```

Keep this terminal open while the client is running.

## Client execution

In a second terminal, from the same project root:

```bash
java -cp target/classes com.chat.ChatClient
```

Then type messages and press Enter. Example:

```text
You: Hello server
Server received: Hello server
```

Type `/quit` to disconnect:

```text
You: /quit
Server: Goodbye. You have been disconnected.
Disconnected from the server.
```

## Notes for Day 1

- The server accepts **one** client and then exits after that client disconnects.
- Communication is request-response: the client sends one message, then waits for the server reply.
- Multithreading, multiple clients, WebSocket, and a browser UI are planned for later days.
