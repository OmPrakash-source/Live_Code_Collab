// Left Editor (Screen A) controller

let editorA = null;

function initEditorA(roomId = null, initialCode = '', language = 'javascript') {
    if (!editorA) {
        editorA = new EditorComponent('A', 'editorContainerA');
    }
    return editorA.init(roomId, initialCode, language);
}

window.addEventListener('socket:code_update_A', (e) => {
    const { senderId, code } = e.detail || {};
    if (!editorA || senderId === window.getCurrentUserId()) return;
    editorA.applyRemoteCode(code);
});

window.addEventListener('socket:cursor_update_A', (e) => {
    const { senderId, username, cursor } = e.detail || {};
    if (!editorA || senderId === window.getCurrentUserId()) return;
    editorA.applyRemoteCursor(senderId, username, cursor);
});

window.addEventListener('socket:user_left', (e) => {
    const { senderId } = e.detail || {};
    if (editorA && senderId) {
        editorA.removeRemoteCursor(senderId);
    }
});

window.editorA = {
    init: initEditorA,
    getValue: () => (editorA ? editorA.getValue() : ''),
    setLanguage: (lang) => editorA && editorA.setLanguage(lang),
    setRoomId: (roomId) => editorA && editorA.setRoomId(roomId),
    layout: () => editorA && editorA.layout()
};
