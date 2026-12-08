// Main Frontend App Logic - Room create/join, Chat, aur Code Run handle karta hai

let currentRoomId = null;
let currentUserId = null;
let unreadChatCount = 0;

function generateRandomId(len = 12) {
    const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
    let out = '';
    for (let i = 0; i < len; i++) {
        out += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return out;
}

function getOrCreateUserId() {
    const key = 'realtime_editor_user_id';
    let id = localStorage.getItem(key);
    if (!id) {
        id = generateRandomId(12);
        localStorage.setItem(key, id);
    }
    return id;
}

function getCurrentUsername() {
    const input = document.getElementById('usernameInput');
    const val = input ? input.value.trim() : '';
    return val || `User-${(currentUserId || 'anon').slice(0, 4)}`;
}

window.getCurrentUserId = () => currentUserId;
window.getCurrentUsername = getCurrentUsername;

function loadMonaco() {
    return new Promise((resolve) => {
        window.require.config({
            paths: {
                vs: 'https://cdnjs.cloudflare.com/ajax/libs/monaco-editor/0.44.0/min/vs'
            }
        });
        window.require(['vs/editor/editor.main'], () => resolve());
    });
}

function setCurrentRoomUI(roomId) {
    const label = document.getElementById('currentRoomLabel');
    const copyBtn = document.getElementById('copyLinkBtn');
    const chatInput = document.getElementById('chatInput');
    const chatSendBtn = document.getElementById('chatSendBtn');

    if (roomId) {
        label.textContent = `Room: ${roomId}`;
        label.style.display = 'inline-block';
        copyBtn.style.display = 'inline-block';
        chatInput.disabled = false;
        chatSendBtn.disabled = false;
    } else {
        label.style.display = 'none';
        copyBtn.style.display = 'none';
        chatInput.disabled = true;
        chatSendBtn.disabled = true;
    }
}

function updateActiveUsersBadge(count) {
    const badge = document.getElementById('activeUsersBadge');
    if (!badge) return;
    if (currentRoomId && typeof count === 'number') {
        badge.textContent = `${count} online`;
        badge.style.display = 'inline-block';
    } else {
        badge.style.display = 'none';
    }
}

function updateChatBadge(count) {
    const badge = document.getElementById('chatBadge');
    if (!badge) return;
    unreadChatCount = count;
    if (unreadChatCount > 0) {
        badge.textContent = String(unreadChatCount);
        badge.style.display = 'inline-block';
    } else {
        badge.style.display = 'none';
    }
}

function clearChatMessages() {
    const container = document.getElementById('chatMessages');
    container.innerHTML = '';
    updateChatBadge(0);
}

function formatTime(isoString) {
    if (!isoString) return '';
    try {
        const d = new Date(isoString);
        return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    } catch {
        return '';
    }
}

function appendChatMessage({ userId, username, message, timestamp }) {
    const container = document.getElementById('chatMessages');
    const emptyState = document.getElementById('chatEmptyState');
    if (emptyState) emptyState.remove();

    const isNearBottom =
        container.scrollHeight - container.scrollTop - container.clientHeight < 60;

    const wrapper = document.createElement('div');
    const isSelf = userId === currentUserId;
    wrapper.className = `chat-message ${isSelf ? 'self' : ''}`;

    const meta = document.createElement('div');
    meta.className = 'chat-msg-meta';

    const nameSpan = document.createElement('span');
    nameSpan.textContent = isSelf ? 'You' : (username || 'Guest');

    const timeSpan = document.createElement('span');
    timeSpan.className = 'chat-msg-time';
    timeSpan.textContent = formatTime(timestamp);

    meta.appendChild(nameSpan);
    meta.appendChild(timeSpan);

    const textDiv = document.createElement('div');
    textDiv.className = 'chat-msg-text';
    textDiv.textContent = message; // textContent use kiya taaki XSS safe rahe

    wrapper.appendChild(meta);
    wrapper.appendChild(textDiv);
    container.appendChild(wrapper);

    if (isNearBottom || isSelf) {
        container.scrollTop = container.scrollHeight;
        updateChatBadge(0);
    } else {
        updateChatBadge(unreadChatCount + 1);
    }
}

function appendSystemMessage(text) {
    const container = document.getElementById('chatMessages');
    const emptyState = document.getElementById('chatEmptyState');
    if (emptyState) emptyState.remove();

    const div = document.createElement('div');
    div.className = 'chat-message system';
    div.textContent = text;
    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

async function createRoom(language) {
    try {
        const res = await fetch('/room/create', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ language })
        });
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            alert(data.error || 'Failed to create room');
            return null;
        }
        return data.roomId;
    } catch (err) {
        alert('Network error while creating room');
        return null;
    }
}

async function joinRoom(roomId, requestedLanguage) {
    const cleanRoomId = (roomId || '').trim();
    if (!cleanRoomId) {
        alert('Enter a valid room ID');
        return;
    }

    if (currentRoomId && currentRoomId !== cleanRoomId) {
        window.socketApi.leaveRoom({
            roomId: currentRoomId,
            userId: currentUserId,
            username: getCurrentUsername()
        });
    }

    try {
        const params = new URLSearchParams({
            createIfMissing: 'true',
            language: requestedLanguage || 'javascript'
        });
        const res = await fetch(`/room/${encodeURIComponent(cleanRoomId)}?${params.toString()}`);
        const state = await res.json().catch(() => ({}));
        if (!res.ok) {
            alert(state.error || 'Failed to load room');
            return;
        }

        currentRoomId = state.roomId;
        setCurrentRoomUI(currentRoomId);

        const languageSelect = document.getElementById('languageSelect');
        languageSelect.value = state.language;

        // Server se aaya saved code dono editors me load karo
        window.editorA.init(currentRoomId, state.codeA || '', state.language);
        window.editorB.init(currentRoomId, state.codeB || '', state.language);

        // Purani chat history load karo
        clearChatMessages();
        if (Array.isArray(state.messages) && state.messages.length > 0) {
            for (let i = 0; i < state.messages.length; i++) {
                appendChatMessage(state.messages[i]);
            }
        } else {
            appendSystemMessage(`Joined room ${currentRoomId}`);
        }

        const urlParams = new URLSearchParams(window.location.search);
        urlParams.set('roomId', currentRoomId);
        window.history.replaceState({}, '', `?${urlParams.toString()}`);

        await window.socketApi.connect();
        window.socketApi.joinRoom({
            roomId: currentRoomId,
            userId: currentUserId,
            username: getCurrentUsername(),
            language: state.language
        });
    } catch (err) {
        console.error('joinRoom failed:', err);
        alert('Network error while joining room');
    }
}

async function compileCode() {
    const activeEditorSelect = document.getElementById('activeEditorSelect');
    const languageSelect = document.getElementById('languageSelect');
    const stdinEl = document.getElementById('stdinInput');
    const stdoutEl = document.getElementById('stdout');
    const stderrEl = document.getElementById('stderr');
    const execMetaEl = document.getElementById('executionMeta');
    const runBtn = document.getElementById('runCodeBtn');

    const editorId = activeEditorSelect.value;
    const language = languageSelect.value;
    const stdin = stdinEl.value;
    const code = editorId === 'A' ? window.editorA.getValue() : window.editorB.getValue();

    if (!code.trim()) {
        alert('Selected editor is empty');
        return;
    }

    stdoutEl.textContent = '';
    stderrEl.textContent = '';
    execMetaEl.textContent = 'Running...';
    runBtn.disabled = true;

    try {
        const res = await fetch('/compile', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ code, language, stdin })
        });
        const data = await res.json().catch(() => ({}));

        if (!res.ok) {
            stderrEl.textContent = data.error || 'Compilation failed';
            execMetaEl.textContent = 'Error';
            return;
        }

        stdoutEl.textContent = data.stdout || '';
        stderrEl.textContent = data.stderr || '';
        const statusText = data.status ? `${data.status} | ` : '';
        execMetaEl.textContent = `${statusText}time=${data.time ?? '-'}s, memory=${data.memory ?? '-'} KB`;
    } catch (err) {
        stderrEl.textContent = 'Network/Server error while compiling';
        execMetaEl.textContent = 'Error';
    } finally {
        runBtn.disabled = false;
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    currentUserId = getOrCreateUserId();

    const usernameInput = document.getElementById('usernameInput');
    const roomIdInput = document.getElementById('roomIdInput');
    const createRoomBtn = document.getElementById('createRoomBtn');
    const joinRoomBtn = document.getElementById('joinRoomBtn');
    const copyLinkBtn = document.getElementById('copyLinkBtn');
    const languageSelect = document.getElementById('languageSelect');
    const runCodeBtn = document.getElementById('runCodeBtn');
    const chatForm = document.getElementById('chatForm');
    const chatInput = document.getElementById('chatInput');
    const chatMessages = document.getElementById('chatMessages');
    const connectionStatusEl = document.getElementById('connectionStatus');

    const savedName = localStorage.getItem('realtime_editor_username');
    if (savedName) {
        usernameInput.value = savedName;
    }
    usernameInput.addEventListener('input', () => {
        localStorage.setItem('realtime_editor_username', usernameInput.value.trim());
    });

    window.addEventListener('socket:connection_status', (e) => {
        const status = e.detail?.status;
        if (!connectionStatusEl) return;
        connectionStatusEl.className = `status-pill status-${status}`;
        if (status === 'connected') connectionStatusEl.textContent = 'Connected';
        else if (status === 'connecting') connectionStatusEl.textContent = 'Connecting...';
        else connectionStatusEl.textContent = 'Reconnecting...';
    });

    chatMessages.addEventListener('scroll', () => {
        if (chatMessages.scrollHeight - chatMessages.scrollTop - chatMessages.clientHeight < 30) {
            updateChatBadge(0);
        }
    });

    // Pehle Monaco editor aur WebSocket dono ready hone do
    await Promise.all([loadMonaco(), window.socketApi.connect()]);

    const urlParams = new URLSearchParams(window.location.search);
    const urlRoomId = urlParams.get('roomId');

    if (urlRoomId) {
        roomIdInput.value = urlRoomId;
        await joinRoom(urlRoomId, languageSelect.value);
    } else {
        window.editorA.init(null, '// Screen A - Create or join a room to collaborate\n', languageSelect.value);
        window.editorB.init(null, '// Screen B - Create or join a room to collaborate\n', languageSelect.value);
    }

    createRoomBtn.addEventListener('click', async () => {
        const language = languageSelect.value;
        const roomId = await createRoom(language);
        if (!roomId) return;
        roomIdInput.value = roomId;
        await joinRoom(roomId, language);
    });

    joinRoomBtn.addEventListener('click', async () => {
        await joinRoom(roomIdInput.value, languageSelect.value);
    });

    copyLinkBtn.addEventListener('click', async () => {
        try {
            await navigator.clipboard.writeText(window.location.href);
            const original = copyLinkBtn.textContent;
            copyLinkBtn.textContent = 'Copied!';
            setTimeout(() => { copyLinkBtn.textContent = original; }, 1500);
        } catch {
            alert('Share this URL: ' + window.location.href);
        }
    });

    languageSelect.addEventListener('change', () => {
        const language = languageSelect.value;
        window.editorA.setLanguage(language);
        window.editorB.setLanguage(language);

        if (currentRoomId) {
            window.socketApi.emitLanguageChange(currentRoomId, currentUserId, language);
        }
    });

    runCodeBtn.addEventListener('click', compileCode);

    chatForm.addEventListener('submit', (e) => {
        e.preventDefault();
        if (!currentRoomId) return;
        const msg = chatInput.value.trim();
        if (!msg) return;

        window.socketApi.sendMessage(
            currentRoomId,
            currentUserId,
            getCurrentUsername(),
            msg
        );
        chatInput.value = '';
    });

    window.addEventListener('socket:language_change', (e) => {
        const { senderId, language } = e.detail || {};
        if (!language || senderId === currentUserId) return;
        languageSelect.value = language;
        window.editorA.setLanguage(language);
        window.editorB.setLanguage(language);
    });

    window.addEventListener('socket:receive_message', (e) => {
        const { senderId, username, message, timestamp } = e.detail || {};
        if (!message) return;
        appendChatMessage({ userId: senderId, username, message, timestamp });
    });

    window.addEventListener('socket:user_joined', (e) => {
        const { senderId, username, activeCount } = e.detail || {};
        updateActiveUsersBadge(activeCount);
        if (senderId !== currentUserId) {
            appendSystemMessage(`${username || 'A collaborator'} joined the room`);
        }
    });

    window.addEventListener('socket:user_left', (e) => {
        const { senderId, username, activeCount } = e.detail || {};
        updateActiveUsersBadge(activeCount);
        if (senderId !== currentUserId) {
            appendSystemMessage(`${username || 'A collaborator'} left the room`);
        }
    });

    window.addEventListener('socket:error_message', (e) => {
        const { message } = e.detail || {};
        if (message) alert(message);
    });
});
