package com.texteditor.workspace;

import com.texteditor.editor.Editor;

import java.nio.file.Path;

public class WorkspaceFile {
    private final Path path;
    private final Editor editor;
    private boolean loggingEnabled;

    public WorkspaceFile(Path path, Editor editor) {
        this.path = path;
        this.editor = editor;
    }

    public Path getPath() {
        return path;
    }

    public String getDisplayName() {
        return path.getFileName() == null ? path.toString() : path.getFileName().toString();
    }

    public Editor getEditor() {
        return editor;
    }

    public boolean isLoggingEnabled() {
        return loggingEnabled;
    }

    public void setLoggingEnabled(boolean loggingEnabled) {
        this.loggingEnabled = loggingEnabled;
    }
}

