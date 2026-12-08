// Reusable Monaco Editor class - Screen A aur Screen B dono isi se bante hain

const MONACO_LANGUAGE_MAP = {
    c: 'c',
    cpp: 'cpp',
    java: 'java',
    python: 'python',
    javascript: 'javascript',
    php: 'php'
};

class EditorComponent {
    constructor(editorId, containerId) {
        this.editorId = editorId; // 'A' ya 'B'
        this.containerId = containerId;
        this.roomId = null;
        this.editor = null;
        this.isApplyingRemoteChange = false;
        this.remoteCursorDecorations = {};
    }

    init(roomId = null, initialCode = '', language = 'javascript') {
        this.roomId = roomId;

        if (this.editor) {
            this.applyRemoteCode(initialCode);
            this.setLanguage(language);
            this.clearAllRemoteCursors();
            return this;
        }

        const container = document.getElementById(this.containerId);
        if (!container) {
            console.error(`Container ${this.containerId} not found`);
            return null;
        }

        this.editor = monaco.editor.create(container, {
            value: initialCode,
            language: MONACO_LANGUAGE_MAP[language] || 'javascript',
            theme: 'vs-dark',
            automaticLayout: true,
            minimap: { enabled: false },
            fontSize: 13,
            scrollBeyondLastLine: false
        });

        // Jab user khud type kare toh server ko bhejo
        this.editor.onDidChangeModelContent(() => {
            if (this.isApplyingRemoteChange) return;
            if (!this.roomId) return;
            const code = this.editor.getValue();
            window.socketApi.emitCodeChange(
                this.editorId,
                this.roomId,
                window.getCurrentUserId(),
                code
            );
        });

        // Jab user cursor move kare toh dusre users ko position dikhao
        this.editor.onDidChangeCursorSelection((e) => {
            if (!this.roomId) return;
            const sel = e.selection;
            window.socketApi.emitCursorChange(
                this.editorId,
                this.roomId,
                window.getCurrentUserId(),
                window.getCurrentUsername(),
                { line: sel.positionLineNumber, column: sel.positionColumn }
            );
        });

        return this;
    }

    // Dusre user ka code apply karte waqt apna cursor position kharab nahi hone deta
    applyRemoteCode(code) {
        if (!this.editor || typeof code !== 'string') return;
        const model = this.editor.getModel();
        if (!model || model.getValue() === code) return;

        const prevPosition = this.editor.getPosition();
        const prevScrollTop = this.editor.getScrollTop();

        this.isApplyingRemoteChange = true;
        try {
            model.pushEditOperations(
                [],
                [{ range: model.getFullModelRange(), text: code }],
                () => null
            );
            if (prevPosition) {
                const lineCount = model.getLineCount();
                const safeLine = Math.min(prevPosition.lineNumber, lineCount);
                const maxCol = model.getLineMaxColumn(safeLine);
                const safeCol = Math.min(prevPosition.column, maxCol);
                this.editor.setPosition({ lineNumber: safeLine, column: safeCol });
            }
            this.editor.setScrollTop(prevScrollTop);
        } finally {
            this.isApplyingRemoteChange = false;
        }
    }

    applyRemoteCursor(userId, username, cursor) {
        if (!this.editor || !userId || !cursor) return;
        const model = this.editor.getModel();
        if (!model) return;

        const safeLine = Math.max(1, Math.min(cursor.line, model.getLineCount()));
        const safeCol = Math.max(1, Math.min(cursor.column, model.getLineMaxColumn(safeLine)));

        const prev = this.remoteCursorDecorations[userId] || [];
        const range = new monaco.Range(safeLine, safeCol, safeLine, safeCol);

        this.remoteCursorDecorations[userId] = this.editor.deltaDecorations(prev, [
            {
                range,
                options: {
                    className: 'remote-cursor',
                    hoverMessage: { value: `**${username || userId}**` },
                    stickiness: monaco.editor.TrackedRangeStickiness.NeverGrowsWhenTypingAtEdges
                }
            }
        ]);
    }

    removeRemoteCursor(userId) {
        if (!this.editor || !this.remoteCursorDecorations[userId]) return;
        this.editor.deltaDecorations(this.remoteCursorDecorations[userId], []);
        delete this.remoteCursorDecorations[userId];
    }

    clearAllRemoteCursors() {
        if (!this.editor) return;
        const userIds = Object.keys(this.remoteCursorDecorations);
        for (let i = 0; i < userIds.length; i++) {
            this.removeRemoteCursor(userIds[i]);
        }
    }

    setLanguage(language) {
        if (!this.editor) return;
        const monacoLang = MONACO_LANGUAGE_MAP[language] || 'javascript';
        monaco.editor.setModelLanguage(this.editor.getModel(), monacoLang);
    }

    getValue() {
        return this.editor ? this.editor.getValue() : '';
    }

    setRoomId(roomId) {
        this.roomId = roomId;
    }
}
