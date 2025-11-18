package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

public class InsertCommand extends AbstractTextCommand {
    private final int line;
    private final int column;
    private final String text;

    public InsertCommand(WorkspaceFile file, int line, int column, String text) {
        super("insert", line + ":" + column + " \"" + text + "\"", file);
        this.line = line;
        this.column = column;
        this.text = text;
    }

    @Override
    protected void perform(Editor editor) {
        editor.insert(line, column, text);
    }
}

