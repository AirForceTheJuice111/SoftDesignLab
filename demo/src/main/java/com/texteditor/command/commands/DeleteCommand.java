package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

public class DeleteCommand extends AbstractTextCommand {
    private final int line;
    private final int column;
    private final int length;

    public DeleteCommand(WorkspaceFile file, int line, int column, int length) {
        super("delete", line + ":" + column + " " + length, file);
        this.line = line;
        this.column = column;
        this.length = length;
    }

    @Override
    protected void perform(Editor editor) {
        editor.delete(line, column, length);
    }
}

