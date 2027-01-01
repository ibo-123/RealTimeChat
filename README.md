# Real-Time Chat Application

A university project that builds a chat application with Java socket programming.

**Day 1** implemented a simple TCP client-server program for one client.  
**Day 2** added multithreading so several terminal clients can connect at the same time.  
**Day 3** adds a browser interface. Browser users connect through a WebSocket bridge, and the bridge joins the existing TCP chat server as a normal client.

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
- Java-WebSocket 1.5.6
- Gson 2.10.1
- HTML5, CSS3, and vanilla JavaScript

## Project structure

```text
RealTimeChat/
├── pom.xml
├── README.md
├── frontend/
│   ├── index.html
│   ├── style.css
│   └── script.js
├── screenshots/
└── src/
    └── main/
        └── java/
            └── com/
                └── chat/
                    ├── ChatServer.java
                    ├── ChatClient.java
                    ├── ClientHandler.java
                    └── WebSocketBridge.java
```

| File | Role |
| --- | --- |
| `ChatServer.java` | Central TCP chat server on port 5000 |
| `ClientHandler.java` | Handles one TCP client on a separate thread |
| `ChatClient.java` | Terminal client for `localhost:5000` |
| `WebSocketBridge.java` | Accepts browser WebSocket connections on port 8887 and forwards them to the TCP server |
| `frontend/index.html` | Browser chat page |
| `frontend/style.css` | Chat layout and responsive styles |
| `frontend/script.js` | Connects the browser to the WebSocket bridge |

## Day 3 architecture

The TCP server remains the central chat system.

1. Start `ChatServer` on port 5000.
2. Start `WebSocketBridge` on port 8887.
3. The browser opens a WebSocket to `ws://localhost:8887`.
4. When a user joins, the bridge opens a normal TCP `Socket` to `localhost:5000`.
5. `ChatServer` still treats that connection as one more client, with its own `ClientHandler` thread.
6. Browser messages are converted from JSON to TCP text, then broadcast by the existing server logic.
7. TCP messages from the server are converted back to JSON and shown in the browser.

Terminal clients can stay connected to port 5000 at the same time as browser users.

## Compilation

From the project root (`RealTimeChat`):

```bash
mvn compile
mvn dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
```

The second command writes the Java-WebSocket and Gson jar paths needed to run the bridge.

## How to start the Java server

```bash
java -cp target/classes com.chat.ChatServer
```

You should see:

```text
Chat server started on port 5000
Waiting for clients to connect...
```

Keep this terminal open.

## How to start the WebSocket bridge

In a second terminal:

```bash
java -cp "target/classes:$(cat target/classpath.txt)" com.chat.WebSocketBridge
```

You should see:

```text
WebSocket bridge started on port 8887
```

Keep this terminal open as well.

## How to open the frontend

Open `frontend/index.html` in a browser, or serve the folder:

```bash
cd frontend
python3 -m http.server 5500
```

Then visit [http://localhost:5500](http://localhost:5500).

Enter a username and click **Join chat**.

## How the browser communicates with Java

1. JavaScript creates `new WebSocket("ws://localhost:8887")`.
2. The browser sends JSON, for example:

```json
{"type":"join","username":"Amina"}
{"type":"message","text":"Hello everyone"}
```

3. `WebSocketBridge` reads that JSON with Gson.
4. The bridge sends plain text to `ChatServer` over TCP.
5. `ChatServer` broadcasts the message to every other connected client.
6. The bridge converts incoming TCP lines back to JSON and the browser displays them without refreshing the page.

## How to test with multiple browser tabs

1. Start `ChatServer`.
2. Start `WebSocketBridge`.
3. Open [http://localhost:5500](http://localhost:5500) in two or more tabs.
4. Join with a different username in each tab.
5. Send messages from one tab and confirm they appear in the others.
6. Optionally start a terminal client:

```bash
java -cp target/classes com.chat.ChatClient
```

Messages should travel between the terminal client and the browser tabs.

## Terminal client execution

```bash
java -cp target/classes com.chat.ChatClient
```

Type `/quit` to disconnect a terminal client. Closing a browser tab disconnects only that browser user.

## Notes for Day 3

- `ChatServer` is still the only chat room.
- The WebSocket bridge does not replace the TCP server.
- Day 1 and Day 2 terminal behavior is preserved.
- Authentication and databases are not part of this day.
