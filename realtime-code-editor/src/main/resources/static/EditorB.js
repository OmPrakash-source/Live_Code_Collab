// Right Editor (Screen B) controller

let editorB = null;

function initEditorB(roomId = null, initialCode = '', language = 'javascript') {
    if (!editorB) {
        editorB = new EditorComponent('B', 'editorContainerB');
    }
    return editorB.init(roomId, initialCode, language);
}

window.addEventListener('socket:code_update_B', (e) => {
    const { senderId, code } = e.detail || {};
    if (!editorB || senderId === window.getCurrentUserId()) return;
    editorB.applyRemoteCode(code);
});

window.addEventListener('socket:cursor_update_B', (e) => {
    const { senderId, username, cursor } = e.detail || {};
    if (!editorB || senderId === window.getCurrentUserId()) return;
    editorB.applyRemoteCursor(senderId, username, cursor);
});

window.addEventListener('socket:user_left', (e) => {
    const { senderId } = e.detail || {};
    if (editorB && senderId) {
        editorB.removeRemoteCursor(senderId);
    }
});

window.editorB = {
    init: initEditorB,
    getValue: () => (editorB ? editorB.getValue() : ''),
    setLanguage: (lang) => editorB && editorB.setLanguage(lang),
    setRoomId: (roomId) => editorB && editorB.setRoomId(roomId),
    layout: () => editorB && editorB.layout()
};
