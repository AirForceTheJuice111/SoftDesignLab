package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

/**
 * 删除命令（Command模式）
 * 
 * <p>从指定位置删除指定长度的文本。
 * 继承AbstractTextCommand，自动支持undo/redo功能。
 */
public class DeleteCommand extends AbstractTextCommand {
    /** 行号（从1开始） */
    private final int line;
    /** 列号（从1开始） */
    private final int column;
    /** 删除长度 */
    private final int length;

    /**
     * 构造函数
     * 
     * @param file 关联的工作区文件
     * @param line 行号（从1开始）
     * @param column 列号（从1开始）
     * @param length 删除长度
     */
    public DeleteCommand(WorkspaceFile file, int line, int column, int length) {
        super("delete", line + ":" + column + " " + length, file);
        this.line = line;
        this.column = column;
        this.length = length;
    }

    /**
     * 执行删除操作
     * 
     * @param editor 编辑器实例
     */
    @Override
    protected void perform(Editor editor) {
        editor.delete(line, column, length);
    }
}

