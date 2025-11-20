package com.texteditor.command;

import com.texteditor.support.ConsoleLoggingExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(ConsoleLoggingExtension.class)
class CommandHistoryTest {

    @Test
    @DisplayName("command undo/redo: revert and reapply last text command")
    void undoAndRedoReplayCommandExecution() {
        CommandHistory history = new CommandHistory();
        StubCommand command = new StubCommand(true);

        command.execute();
        history.record(command);

        assertTrue(history.undo());
        assertTrue(command.undoCalled);
        assertTrue(history.redo());
        assertEquals(2, command.executeCount);
    }

    @Test
    @DisplayName("command undo: non-undoable commands stay out of stack")
    void nonUndoableCommandsAreIgnored() {
        CommandHistory history = new CommandHistory();
        StubCommand nonUndoable = new StubCommand(false);
        nonUndoable.execute();
        history.record(nonUndoable);
        assertFalse(history.undo());
    }

    private static class StubCommand implements Command {
        private final boolean undoable;
        int executeCount;
        boolean undoCalled;

        private StubCommand(boolean undoable) {
            this.undoable = undoable;
        }

        @Override
        public void execute() {
            executeCount++;
        }

        @Override
        public void undo() {
            undoCalled = true;
        }

        @Override
        public boolean isUndoable() {
            return undoable;
        }

        @Override
        public String name() {
            return "stub";
        }

        @Override
        public String args() {
            return "";
        }
    }
}

