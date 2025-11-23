package com.texteditor;

import com.texteditor.command.CommandHistory;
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

public class Main {
    public static void main(String[] args) {
        EventBus eventBus = new SimpleEventBus();
        LoggingService loggingService = new LoggingService(eventBus);
        Workspace workspace = new WorkspaceImpl(eventBus, loggingService);
        WorkspaceCaretaker caretaker = new WorkspaceCaretaker();
        CommandHistory history = new CommandHistory();

        restoreWorkspace(workspace, caretaker);
        eventBus.publish(new Event(EventType.SESSION_STARTED, Map.of()));

        try (Scanner scanner = new Scanner(System.in)) {
            CommandProcessor processor = new CommandProcessor(workspace, history, eventBus, loggingService, scanner, caretaker);
            System.out.println("命令行文本编辑器已启动，输入命令开始操作 (exit 退出)");
            boolean running = true;
            while (running) {
                System.out.print("> ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String line = scanner.nextLine();
                running = processor.process(line);
            }
            processor.persistWorkspaceState();
        }
    }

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

