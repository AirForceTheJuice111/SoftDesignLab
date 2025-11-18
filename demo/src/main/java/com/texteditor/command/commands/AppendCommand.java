package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

public class AppendCommand extends AbstractTextCommand {
    private final String text;

    public AppendCommand(WorkspaceFile file, String text) {
        super("append", "\"" + text + "\"", file);
        this.text = text;
    }

    @Override
    protected void perform(Editor editor) {
        editor.append(text);
    }
}

