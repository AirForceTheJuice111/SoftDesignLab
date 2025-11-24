package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

/**
 * 插入命令（Command模式）
 * 
 * <p>在指定位置插入文本。
 * 继承AbstractTextCommand，自动支持undo/redo功能。
 */
public class InsertCommand extends AbstractTextCommand {
    /** 行号（从1开始） */
    private final int line;
    /** 列号（从1开始） */
    private final int column;
    /** 要插入的文本 */
    private final String text;

    /**
     * 构造函数
     * 
     * @param file 关联的工作区文件
     * @param line 行号（从1开始）
     * @param column 列号（从1开始）
     * @param text 要插入的文本
     */
    public InsertCommand(WorkspaceFile file, int line, int column, String text) {
        super("insert", line + ":" + column + " \"" + text + "\"", file);
        this.line = line;
        this.column = column;
        this.text = text;
    }

    /**
     * 执行插入操作
     * 
     * @param editor 编辑器实例
     */
    @Override
    protected void perform(Editor editor) {
        editor.insert(line, column, text);
    }
}

