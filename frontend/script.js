const WEBSOCKET_URL = "ws://localhost:8887";

const joinScreen = document.getElementById("joinScreen");
const joinForm = document.getElementById("joinForm");
const usernameInput = document.getElementById("usernameInput");
const joinStatus = document.getElementById("joinStatus");
const chatApp = document.getElementById("chatApp");
const currentUserLabel = document.getElementById("currentUserLabel");
const connectionStatus = document.getElementById("connectionStatus");
const userList = document.getElementById("userList");
const messageList = document.getElementById("messageList");
const messageForm = document.getElementById("messageForm");
const messageInput = document.getElementById("messageInput");
const leaveButton = document.getElementById("leaveButton");
const sidebar = document.getElementById("sidebar");
const openSidebar = document.getElementById("openSidebar");
const closeSidebar = document.getElementById("closeSidebar");

let socket = null;
let username = "";
let joined = false;

joinForm.addEventListener("submit", function (event) {
    event.preventDefault();
    username = usernameInput.value.trim();

    if (username === "") {
        joinStatus.textContent = "Please enter a username.";
        return;
    }

    connectToBridge();
});

messageForm.addEventListener("submit", function (event) {
    event.preventDefault();
    sendCurrentMessage();
});

messageInput.addEventListener("keydown", function (event) {
    if (event.key === "Enter") {
        event.preventDefault();
        sendCurrentMessage();
    }
});

leaveButton.addEventListener("click", function () {
    leaveChat();
});

openSidebar.addEventListener("click", function () {
    sidebar.classList.add("open");
});

closeSidebar.addEventListener("click", function () {
    sidebar.classList.remove("open");
});

function connectToBridge() {
    joinStatus.textContent = "Connecting...";
    socket = new WebSocket(WEBSOCKET_URL);

    socket.addEventListener("open", function () {
        setStatus("Online", "online");
        socket.send(JSON.stringify({
            type: "join",
            username: username
        }));
    });

    socket.addEventListener("message", function (event) {
        const packet = JSON.parse(event.data);
        handleServerPacket(packet);
    });

    socket.addEventListener("close", function () {
        setStatus("Offline", "offline");
        if (joined) {
            addSystemMessage("Disconnected from the chat server.");
        } else {
            joinStatus.textContent = "Could not connect. Start ChatServer and WebSocketBridge first.";
        }
        joined = false;
    });

    socket.addEventListener("error", function () {
        setStatus("Offline", "offline");
        joinStatus.textContent = "Connection error. Check that the Java servers are running.";
    });
}

function handleServerPacket(packet) {
    if (packet.type === "error") {
        if (!joined) {
            joinStatus.textContent = packet.text;
        } else {
            addSystemMessage(packet.text);
        }
        return;
    }

    if (packet.type === "status") {
        if (packet.text.indexOf("Disconnected") !== -1) {
            setStatus("Offline", "offline");
            addSystemMessage(packet.text);
        }
        return;
    }

    if (packet.type === "users") {
        renderUsers(packet.users || []);
        if (!joined) {
            showChatScreen();
        }
        return;
    }

    if (packet.type === "system") {
        if (!joined) {
            showChatScreen();
        }
        addSystemMessage(packet.text, packet.timestamp);
        return;
    }

    if (packet.type === "chat") {
        addChatMessage(packet);
    }
}

function showChatScreen() {
    joined = true;
    joinScreen.classList.add("hidden");
    chatApp.classList.remove("hidden");
    currentUserLabel.textContent = "Signed in as " + username;
    messageInput.focus();
}

function sendCurrentMessage() {
    const text = messageInput.value.trim();

    if (!joined || socket === null || socket.readyState !== WebSocket.OPEN) {
        addSystemMessage("You are not connected.");
        return;
    }

    if (text === "") {
        return;
    }

    socket.send(JSON.stringify({
        type: "message",
        text: text
    }));

    // Show the sender's own message immediately
    addChatMessage({
        username: username,
        text: text,
        timestamp: currentTime(),
        ownMessage: true
    });

    messageInput.value = "";
    messageInput.focus();
}

function leaveChat() {
    if (socket !== null && socket.readyState === WebSocket.OPEN) {
        socket.send(JSON.stringify({ type: "leave" }));
        socket.close();
    }

    joined = false;
    chatApp.classList.add("hidden");
    joinScreen.classList.remove("hidden");
    messageList.innerHTML = "";
    userList.innerHTML = "";
    setStatus("Offline", "offline");
    joinStatus.textContent = "You left the chat.";
}

function renderUsers(users) {
    userList.innerHTML = "";
    users.forEach(function (user) {
        const item = document.createElement("li");
        item.textContent = user;
        userList.appendChild(item);
    });
}

function addChatMessage(packet) {
    const wrapper = document.createElement("article");
    wrapper.className = "message" + (packet.ownMessage || packet.username === username ? " own" : "");

    const meta = document.createElement("div");
    meta.className = "message-meta";
    meta.innerHTML = "<strong></strong><span></span>";
    meta.querySelector("strong").textContent = packet.username;
    meta.querySelector("span").textContent = packet.timestamp || currentTime();

    const text = document.createElement("div");
    text.className = "message-text";
    text.textContent = packet.text;

    wrapper.appendChild(meta);
    wrapper.appendChild(text);
    messageList.appendChild(wrapper);
    messageList.scrollTop = messageList.scrollHeight;
}

function addSystemMessage(text, timestamp) {
    const wrapper = document.createElement("article");
    wrapper.className = "message system";
    wrapper.textContent = (timestamp ? timestamp + " · " : "") + text;
    messageList.appendChild(wrapper);
    messageList.scrollTop = messageList.scrollHeight;
}

function setStatus(label, className) {
    connectionStatus.textContent = label;
    connectionStatus.className = "status-pill " + className;
}

function currentTime() {
    return new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}
