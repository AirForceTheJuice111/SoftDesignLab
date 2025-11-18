package com.texteditor.command;

public interface Command {
    void execute();

    void undo();

    boolean isUndoable();

    String name();

    String args();
}

