package com.texteditor.workspace;

import com.texteditor.command.CommandHistory;
import com.texteditor.editor.Editor;

import java.nio.file.Path;

/**
 * 工作区文件封装类
 * 
 * <p>封装一个打开文件的完整状态，包括：
 * <ul>
 *   <li>文件路径（可修改，支持save到新路径）</li>
 *   <li>编辑器实例（负责文本内容管理）</li>
 *   <li>独立的命令历史（每个文件拥有独立的undo/redo栈）</li>
 *   <li>日志开关状态</li>
 * </ul>
 * 
 * <p>设计要点：
 * <ul>
 *   <li>每个WorkspaceFile拥有独立的CommandHistory，确保不同文件的undo/redo互不影响</li>
 *   <li>path字段可修改，支持save命令保存到新路径</li>
 * </ul>
 */
public class WorkspaceFile {
    /** 文件路径（可修改，支持保存到新路径） */
    private Path path;
    /** 编辑器实例（负责文本内容的增删改查） */
    private final Editor editor;
    /** 命令历史（每个文件独立的undo/redo栈） */
    private final CommandHistory commandHistory;
    /** 日志开关状态 */
    private boolean loggingEnabled;

    /**
     * 构造函数
     * 
     * @param path 文件路径
     * @param editor 编辑器实例
     */
    public WorkspaceFile(Path path, Editor editor) {
        this.path = path;
        this.editor = editor;
        // 每个文件拥有独立的命令历史，确保undo/redo互不影响
        this.commandHistory = new CommandHistory();
    }

    public Path getPath() {
        return path;
    }

    public void setPath(Path path) {
        this.path = path;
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

