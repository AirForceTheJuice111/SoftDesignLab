package com.texteditor.command;

import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

import java.util.List;

public abstract class AbstractTextCommand implements Command {
    protected final WorkspaceFile file;
    private final String name;
    private final String args;
    private List<String> beforeSnapshot;

    protected AbstractTextCommand(String name, String args, WorkspaceFile file) {
        this.name = name;
        this.args = args;
        this.file = file;
    }

    @Override
    public final void execute() {
        beforeSnapshot = file.getEditor().snapshot();
        perform(file.getEditor());
    }

    @Override
    public void undo() {
        if (beforeSnapshot != null) {
            file.getEditor().restore(beforeSnapshot);
        }
    }

    @Override
    public boolean isUndoable() {
        return true;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String args() {
        return args;
    }

    protected abstract void perform(Editor editor);
}

