package com.texteditor.command;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 命令历史管理器（Command模式的一部分）
 * 
 * <p>管理命令的撤销（undo）和重做（redo）栈。
 * 每个WorkspaceFile拥有独立的CommandHistory实例，确保不同文件的undo/redo操作互不影响。
 * 
 * <p>工作原理：
 * <ul>
 *   <li>执行新命令时，将命令压入undoStack，并清空redoStack</li>
 *   <li>执行undo时，从undoStack弹出命令并执行undo()，然后将命令压入redoStack</li>
 *   <li>执行redo时，从redoStack弹出命令并执行execute()，然后将命令压入undoStack</li>
 * </ul>
 */
public class CommandHistory {
    /** 撤销栈：存储已执行的可撤销命令 */
    private final Deque<Command> undoStack = new ArrayDeque<>();
    /** 重做栈：存储已撤销的命令，用于重做 */
    private final Deque<Command> redoStack = new ArrayDeque<>();

    /**
     * 记录一个已执行的命令
     * 
     * <p>如果命令可撤销，将其压入undoStack，并清空redoStack
     * （因为新命令的执行会使之前的redo历史失效）。
     * 
     * @param command 要记录的命令
     */
    public void record(Command command) {
        if (command.isUndoable()) {
            undoStack.push(command);
            // 执行新命令后，之前的redo历史失效
            redoStack.clear();
        }
    }

    /**
     * 撤销上一条命令
     * 
     * @return true表示撤销成功，false表示没有可撤销的命令
     */
    public boolean undo() {
        Command command = undoStack.poll();
        if (command == null) {
            return false;
        }
        command.undo();
        // 将撤销的命令放入redo栈，以便后续重做
        redoStack.push(command);
        return true;
    }

    /**
     * 重做上一条撤销的命令
     * 
     * @return true表示重做成功，false表示没有可重做的命令
     */
    public boolean redo() {
        Command command = redoStack.poll();
        if (command == null) {
            return false;
        }
        command.execute();
        // 将重做的命令放回undo栈
        undoStack.push(command);
        return true;
    }

    /**
     * 清空所有命令历史
     */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}

