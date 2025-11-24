package com.texteditor.command;

/**
 * 命令接口（Command模式）
 * 
 * <p>定义了可执行、可撤销的命令的标准接口。
 * 所有文本编辑操作（append、insert、delete、replace）都通过实现此接口来封装。
 * 
 * <p>Command模式的应用：
 * <ul>
 *   <li>将请求封装为对象，使请求参数化、队列化、日志化</li>
 *   <li>支持撤销操作（undo）和重做操作（redo）</li>
 *   <li>每个命令对象包含执行操作所需的所有信息</li>
 * </ul>
 */
public interface Command {
    /**
     * 执行命令
     */
    void execute();

    /**
     * 撤销命令执行
     */
    void undo();

    /**
     * 判断命令是否可撤销
     * 
     * @return true表示可撤销，false表示不可撤销
     */
    boolean isUndoable();

    /**
     * 获取命令名称
     * 
     * @return 命令名称（如"append"、"delete"等）
     */
    String name();

    /**
     * 获取命令参数（用于日志记录）
     * 
     * @return 命令参数字符串
     */
    String args();
}

