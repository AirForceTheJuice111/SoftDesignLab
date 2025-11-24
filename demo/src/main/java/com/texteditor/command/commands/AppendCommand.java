package com.texteditor.command.commands;

import com.texteditor.command.AbstractTextCommand;
import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

/**
 * 追加命令（Command模式）
 * 
 * <p>在文件末尾追加一行文本。
 * 继承AbstractTextCommand，自动支持undo/redo功能。
 */
public class AppendCommand extends AbstractTextCommand {
    /** 要追加的文本 */
    private final String text;

    /**
     * 构造函数
     * 
     * @param file 关联的工作区文件
     * @param text 要追加的文本
     */
    public AppendCommand(WorkspaceFile file, String text) {
        super("append", "\"" + text + "\"", file);
        this.text = text;
    }

    /**
     * 执行追加操作
     * 
     * @param editor 编辑器实例
     */
    @Override
    protected void perform(Editor editor) {
        editor.append(text);
    }
}

