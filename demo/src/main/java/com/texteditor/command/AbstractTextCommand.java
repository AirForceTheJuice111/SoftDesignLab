package com.texteditor.command;

import com.texteditor.editor.Editor;
import com.texteditor.workspace.WorkspaceFile;

import java.util.List;

/**
 * 抽象文本命令基类（Command模式）
 * 
 * <p>为所有文本编辑命令提供通用的实现框架：
 * <ul>
 *   <li>在执行前保存编辑器快照（用于undo）</li>
 *   <li>通过模板方法模式，子类只需实现perform()方法</li>
 *   <li>undo操作通过恢复快照实现</li>
 * </ul>
 * 
 * <p>子类实现：
 * <ul>
 *   <li>AppendCommand - 追加文本</li>
 *   <li>InsertCommand - 插入文本</li>
 *   <li>DeleteCommand - 删除文本</li>
 *   <li>ReplaceCommand - 替换文本</li>
 * </ul>
 */
public abstract class AbstractTextCommand implements Command {
    /** 关联的工作区文件 */
    protected final WorkspaceFile file;
    /** 命令名称 */
    private final String name;
    /** 命令参数（用于日志） */
    private final String args;
    /** 执行前的编辑器快照（用于undo） */
    private List<String> beforeSnapshot;

    /**
     * 构造函数
     * 
     * @param name 命令名称
     * @param args 命令参数
     * @param file 关联的工作区文件
     */
    protected AbstractTextCommand(String name, String args, WorkspaceFile file) {
        this.name = name;
        this.args = args;
        this.file = file;
    }

    /**
     * 执行命令（模板方法）
     * 
     * <p>执行流程：
     * <ol>
     *   <li>保存执行前的编辑器快照</li>
     *   <li>调用子类实现的perform()方法执行具体操作</li>
     * </ol>
     */
    @Override
    public final void execute() {
        // 在执行前保存快照，用于后续undo
        beforeSnapshot = file.getEditor().snapshot();
        perform(file.getEditor());
    }

    /**
     * 撤销命令执行
     * 
     * <p>通过恢复执行前的快照来实现undo。
     */
    @Override
    public void undo() {
        if (beforeSnapshot != null) {
            file.getEditor().restore(beforeSnapshot);
        }
    }

    /**
     * 所有文本编辑命令都是可撤销的
     */
    @Override
    public boolean isUndoable() {
        return true;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String args() {
        return args;
    }

    /**
     * 执行具体的文本编辑操作（由子类实现）
     * 
     * @param editor 编辑器实例
     */
    protected abstract void perform(Editor editor);
}

