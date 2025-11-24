package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

/**
 * 替换命令（Command模式）
 * 
 * <p>在指定位置替换指定长度的文本。
 * 支持空字符串作为替换文本，效果等同于删除。
 * 继承AbstractTextCommand，自动支持undo/redo功能。
 */
public class ReplaceCommand extends AbstractTextCommand {
    /** 行号（从1开始） */
    private final int line;
    /** 列号（从1开始） */
    private final int column;
    /** 要替换的文本长度 */
    private final int length;
    /** 替换后的文本（可为空字符串，效果等同于删除） */
    private final String text;

    /**
     * 构造函数
     * 
     * @param file 关联的工作区文件
     * @param line 行号（从1开始）
     * @param column 列号（从1开始）
     * @param length 要替换的文本长度
     * @param text 替换后的文本（可为空字符串""）
     */
    public ReplaceCommand(WorkspaceFile file, int line, int column, int length, String text) {
        super("replace", line + ":" + column + " " + length + " \"" + text + "\"", file);
        this.line = line;
        this.column = column;
        this.length = length;
        this.text = text;
    }

    /**
     * 执行替换操作
     * 
     * @param editor 编辑器实例
     */
    @Override
    protected void perform(Editor editor) {
        editor.replace(line, column, length, text);
    }
}

