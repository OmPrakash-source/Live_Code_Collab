// STOMP over SockJS WebSocket client - Spring Boot backend se connect karne ke liye

let stompClient = null;
let activeSubscription = null;
let subscribedRoomId = null;
let isConnected = false;
let connectResolvers = [];

function dispatchSocketEvent(eventName, detail) {
    window.dispatchEvent(new CustomEvent(eventName, { detail }));
}

function updateConnectionStatus(status) {
    dispatchSocketEvent('socket:connection_status', { status });
}

// Backend se aane wale room events ko alag-alag UI events me route karta hai
function handleRoomEvent(event) {
    if (!event || !event.type) return;

    switch (event.type) {
        case 'CODE_UPDATE_A':
            dispatchSocketEvent('socket:code_update_A', event);
            break;
        case 'CODE_UPDATE_B':
            dispatchSocketEvent('socket:code_update_B', event);
            break;
        case 'CURSOR_UPDATE_A':
            dispatchSocketEvent('socket:cursor_update_A', event);
            break;
        case 'CURSOR_UPDATE_B':
            dispatchSocketEvent('socket:cursor_update_B', event);
            break;
        case 'LANGUAGE_CHANGE':
            dispatchSocketEvent('socket:language_change', event);
            break;
        case 'CHAT_MESSAGE':
            dispatchSocketEvent('socket:receive_message', event);
            break;
        case 'USER_JOINED':
            dispatchSocketEvent('socket:user_joined', event);
            break;
        case 'USER_LEFT':
            dispatchSocketEvent('socket:user_left', event);
            break;
        default:
            break;
    }
}

function connectSocket() {
    if (isConnected) {
        return Promise.resolve();
    }

    return new Promise((resolve) => {
        connectResolvers.push(resolve);

        if (stompClient) {
            return;
        }

        updateConnectionStatus('connecting');

        stompClient = new window.StompJs.Client({
            webSocketFactory: () => new window.SockJS('/ws'),
            reconnectDelay: 3000,
            heartbeatIncoming: 10000,
            heartbeatOutgoing: 10000,
            onConnect: () => {
                isConnected = true;
                updateConnectionStatus('connected');

                // Agar internet drop ke baad reconnect hua hai toh room wapas join karo
                if (subscribedRoomId && window.currentJoinContext) {
                    subscribeToRoom(subscribedRoomId);
                    publish(`/app/room/${subscribedRoomId}/join`, window.currentJoinContext);
                }

                const pending = connectResolvers;
                connectResolvers = [];
                for (let i = 0; i < pending.length; i++) {
                    pending[i]();
                }
            },
            onWebSocketClose: () => {
                isConnected = false;
                updateConnectionStatus('disconnected');
            },
            onStompError: (frame) => {
                console.error('STOMP error:', frame.headers['message'], frame.body);
                dispatchSocketEvent('socket:error_message', {
                    message: frame.headers['message'] || 'WebSocket connection error'
                });
            }
        });

        stompClient.activate();
    });
}

function subscribeToRoom(roomId) {
    if (activeSubscription) {
        activeSubscription.unsubscribe();
        activeSubscription = null;
    }
    subscribedRoomId = roomId;

    if (!stompClient || !isConnected) return;

    activeSubscription = stompClient.subscribe(`/topic/room/${roomId}`, (frame) => {
        try {
            const data = JSON.parse(frame.body);
            handleRoomEvent(data);
        } catch (err) {
            console.error('Failed to parse room event:', err);
        }
    });
}

function publish(destination, body) {
    if (!stompClient || !isConnected) return;
    stompClient.publish({
        destination,
        body: JSON.stringify(body)
    });
}

const socketApi = {
    connect: connectSocket,

    joinRoom({ roomId, userId, username, language }) {
        window.currentJoinContext = { userId, username, language };
        subscribeToRoom(roomId);
        publish(`/app/room/${roomId}/join`, { userId, username, language });
    },

    leaveRoom({ roomId, userId, username }) {
        if (!roomId) return;
        publish(`/app/room/${roomId}/leave`, { userId, username });
        if (activeSubscription) {
            activeSubscription.unsubscribe();
            activeSubscription = null;
        }
        subscribedRoomId = null;
        window.currentJoinContext = null;
    },

    emitCodeChange(screen, roomId, userId, code) {
        publish(`/app/room/${roomId}/code/${screen}`, { userId, code });
    },

    emitCursorChange(screen, roomId, userId, username, cursor) {
        publish(`/app/room/${roomId}/cursor/${screen}`, { userId, username, cursor });
    },

    emitLanguageChange(roomId, userId, language) {
        publish(`/app/room/${roomId}/language`, { userId, language });
    },

    sendMessage(roomId, userId, username, message) {
        publish(`/app/room/${roomId}/chat`, { userId, username, message });
    }
};

window.socketApi = socketApi;
