let stompClient = null;
let connectedRoomId = null;
let connecting = false;
const monitorRoomId = '1408';

const setStatus = (text) => {
    document.getElementById('status').textContent = text;
};

const setConnected = (connected) => {
    const readOnly = connectedRoomId === monitorRoomId;
    document.getElementById('connect').disabled = connected || connecting;
    document.getElementById('disconnect').disabled = !connected;
    document.getElementById('roomId').disabled = connected || connecting;
    document.getElementById('message').disabled = !connected || readOnly;
    document.getElementById('send').disabled = !connected || readOnly;
    document.getElementById('roomNote').hidden = !connected || !readOnly;
    document.getElementById('chatLine').hidden = !connected;
};

const connect = () => {
    if (connecting || stompClient !== null) return;
    const roomId = document.getElementById('roomId').value.trim();
    if (!/^[1-9][0-9]*$/.test(roomId) || BigInt(roomId) > 9223372036854775807n) {
        setStatus('Укажите положительный номер комнаты без ведущих нулей.');
        return;
    }
    connectedRoomId = roomId;
    connecting = true;
    setConnected(false);
    setStatus('Подключение…');
    document.getElementById('chatLine').replaceChildren();
    const client = Stomp.over(new SockJS('/gs-guide-websocket'));
    client.debug = null;
    stompClient = client;
    client.connect({}, () => {
        if (stompClient !== client) return;
        connecting = false;
        setConnected(true);
        const topic = `/topic/response.${roomId}`;
        const receive = (message) => showMessage(JSON.parse(message.body).messageStr);
        // Запрос истории обрабатывается после регистрации обеих подписок.
        client.subscribe(`/user${topic}`, receive);
        client.subscribe(topic, receive);
        client.send(`/app/history.${roomId}`, {}, '');
        setStatus(`Комната ${roomId}`);
    }, () => {
        if (stompClient !== client) return;
        stompClient = null;
        connectedRoomId = null;
        connecting = false;
        setConnected(false);
        setStatus('Соединение прервано. Проверьте сервер и подключитесь снова.');
    });
};

const disconnect = () => {
    const client = stompClient;
    stompClient = null;
    connectedRoomId = null;
    connecting = false;
    if (client !== null && client.connected) client.disconnect();
    setConnected(false);
    setStatus('Отключено');
};

const sendMsg = () => {
    if (!stompClient?.connected || connectedRoomId === null || connectedRoomId === monitorRoomId) return;
    const input = document.getElementById('message');
    if (input.value.trim() === '') return;
    stompClient.send(`/app/message.${connectedRoomId}`, {}, JSON.stringify({messageStr: input.value}));
    input.value = '';
};

const showMessage = (message) => {
    const row = document.getElementById('chatLine').insertRow(-1);
    row.insertCell(0).textContent = message;
};
