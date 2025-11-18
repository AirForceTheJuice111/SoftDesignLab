package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

public class ReplaceCommand extends AbstractTextCommand {
    private final int line;
    private final int column;
    private final int length;
    private final String text;

    public ReplaceCommand(WorkspaceFile file, int line, int column, int length, String text) {
        super("replace", line + ":" + column + " " + length + " \"" + text + "\"", file);
        this.line = line;
        this.column = column;
        this.length = length;
        this.text = text;
    }

    @Override
    protected void perform(Editor editor) {
        editor.replace(line, column, length, text);
    }
}

