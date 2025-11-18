package com.texteditor.command;

import java.util.ArrayDeque;
import java.util.Deque;

public class CommandHistory {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void record(Command command) {
        if (command.isUndoable()) {
            undoStack.push(command);
            redoStack.clear();
        }
    }

    public boolean undo() {
        Command command = undoStack.poll();
        if (command == null) {
            return false;
        }
        command.undo();
        redoStack.push(command);
        return true;
    }

    public boolean redo() {
        Command command = redoStack.poll();
        if (command == null) {
            return false;
        }
        command.execute();
        undoStack.push(command);
        return true;
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}

