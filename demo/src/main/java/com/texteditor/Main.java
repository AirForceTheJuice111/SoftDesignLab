package com.texteditor;

import com.texteditor.command.CommandProcessor;
import com.texteditor.event.Event;
import com.texteditor.event.EventBus;
import com.texteditor.event.EventType;
import com.texteditor.event.SimpleEventBus;
import com.texteditor.logging.LoggingService;
import com.texteditor.workspace.Workspace;
import com.texteditor.workspace.WorkspaceCaretaker;
import com.texteditor.workspace.WorkspaceImpl;
import com.texteditor.workspace.WorkspaceMemento;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Scanner;

/**
 * 命令行文本编辑器主程序入口
 * 
 * <p>负责初始化核心组件（EventBus、LoggingService、Workspace、WorkspaceCaretaker），
 * 恢复工作区状态，启动命令处理循环，并在退出时持久化工作区状态。
 * 
 * <p>设计模式应用：
 * <ul>
 *   <li>Memento模式：通过WorkspaceCaretaker管理WorkspaceMemento，实现状态持久化</li>
 *   <li>Observer模式：EventBus作为事件总线，LoggingService作为观察者</li>
 * </ul>
 */
public class Main {
    /**
     * 程序入口点
     * 
     * @param args 命令行参数（未使用）
     */
    public static void main(String[] args) {
        // 初始化核心组件
        EventBus eventBus = new SimpleEventBus();
        LoggingService loggingService = new LoggingService(eventBus);
        Workspace workspace = new WorkspaceImpl(eventBus, loggingService);
        WorkspaceCaretaker caretaker = new WorkspaceCaretaker();

        // 恢复上次保存的工作区状态（如果存在）
        restoreWorkspace(workspace, caretaker);
        
        // 发布会话开始事件
        eventBus.publish(new Event(EventType.SESSION_STARTED, Map.of()));

        // 启动命令处理循环
        try (Scanner scanner = new Scanner(System.in)) {
            CommandProcessor processor = new CommandProcessor(workspace, eventBus, loggingService, scanner, caretaker);
            System.out.println("命令行文本编辑器已启动，输入命令开始操作 (exit 退出)");
            boolean running = true;
            while (running) {
                System.out.print("> ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String line = scanner.nextLine();
                // process返回false表示需要退出程序
                running = processor.process(line);
            }
            // 退出前持久化工作区状态
            processor.persistWorkspaceState();
        }
    }

    /**
     * 从持久化文件恢复工作区状态
     * 
     * <p>使用Memento模式：从.editor_workspace文件读取序列化状态，
     * 创建WorkspaceMemento对象，通过WorkspaceCaretaker管理，
     * 最后调用Workspace.loadState()恢复状态。
     * 
     * @param workspace 工作区实例
     * @param caretaker 备忘录管理者（Caretaker角色）
     */
    private static void restoreWorkspace(Workspace workspace, WorkspaceCaretaker caretaker) {
        Path stateFile = workspace.getStateFilePath();
        if (!Files.exists(stateFile)) {
            return;
        }
        try {
            String state = Files.readString(stateFile, StandardCharsets.UTF_8);
            WorkspaceMemento memento = new WorkspaceMemento(state);
            caretaker.saveState(memento);
            workspace.loadState(memento);
        } catch (IOException e) {
            System.err.println("恢复工作区状态失败: " + e.getMessage());
        }
    }
}

