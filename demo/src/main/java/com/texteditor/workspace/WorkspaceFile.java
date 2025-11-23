package com.texteditor.workspace;

import com.texteditor.command.CommandHistory;
import com.texteditor.editor.Editor;

import java.nio.file.Path;

public class WorkspaceFile {
    private final Path path;
    private final Editor editor;
    private final CommandHistory commandHistory;
    private boolean loggingEnabled;

    public WorkspaceFile(Path path, Editor editor) {
        this.path = path;
        this.editor = editor;
        this.commandHistory = new CommandHistory();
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

    public CommandHistory getCommandHistory() {
        return commandHistory;
    }
}

