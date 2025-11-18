package com.texteditor.workspace;

import com.texteditor.editor.Editor;
import com.texteditor.editor.NormalizedEditorDecorator;
import com.texteditor.editor.TextEditor;
import com.texteditor.event.Event;
import com.texteditor.event.EventBus;
import com.texteditor.event.EventType;
import com.texteditor.logging.LoggingService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class WorkspaceImpl implements Workspace {
    private final Map<Path, WorkspaceFile> openFiles = new LinkedHashMap<>();
    private final EventBus eventBus;
    private final LoggingService loggingService;
    private final Path stateFile;
    private Path activePath;

    public WorkspaceImpl(EventBus eventBus, LoggingService loggingService, Path stateFile) {
        this.eventBus = eventBus;
        this.loggingService = loggingService;
        this.stateFile = stateFile;
    }

    public WorkspaceImpl(EventBus eventBus, LoggingService loggingService) {
        this(eventBus, loggingService, Path.of(".editor_workspace"));
    }

    @Override
    public WorkspaceFile loadFile(String filePath) throws IOException {
        Path path = normalize(filePath);
        WorkspaceFile existing = openFiles.get(path);
        if (existing != null) {
            activePath = path;
            return existing;
        }
        List<String> lines = Files.exists(path)
                ? Files.readAllLines(path, StandardCharsets.UTF_8)
                : new ArrayList<>();
        Editor editor = new NormalizedEditorDecorator(new TextEditor(lines));
        if (!Files.exists(path)) {
            editor.setModified(true);
        }
        WorkspaceFile workspaceFile = new WorkspaceFile(path, editor);
        openFiles.put(path, workspaceFile);
        activePath = path;
        if (!lines.isEmpty() && lines.get(0).trim().equals("# log")) {
            workspaceFile.setLoggingEnabled(true);
            loggingService.enable(path);
        }
        publishStatus("load", path);
        return workspaceFile;
    }

    @Override
    public WorkspaceFile initFile(String filePath, boolean withLog) throws IOException {
        Path path = normalize(filePath);
        if (Files.exists(path)) {
            throw new IOException("文件已存在: " + path);
        }
        Editor editor = new NormalizedEditorDecorator(new TextEditor());
        if (withLog) {
            editor.append("# log");
        }
        editor.setModified(true);
        WorkspaceFile workspaceFile = new WorkspaceFile(path, editor);
        openFiles.put(path, workspaceFile);
        activePath = path;
        if (withLog) {
            workspaceFile.setLoggingEnabled(true);
            loggingService.enable(path);
        }
        publishStatus("init", path);
        return workspaceFile;
    }

    @Override
    public void saveFile(String filePath) throws IOException {
        WorkspaceFile workspaceFile = requireFile(filePath);
        Path path = workspaceFile.getPath();
        List<String> lines = workspaceFile.getEditor().snapshot();
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
        workspaceFile.getEditor().setModified(false);
        publishStatus("save", path);
    }

    @Override
    public void saveAllFiles() throws IOException {
        for (WorkspaceFile workspaceFile : new ArrayList<>(openFiles.values())) {
            saveFile(workspaceFile.getPath().toString());
        }
    }

    @Override
    public void closeFile(String filePath, boolean allowDiscard) throws IOException {
        WorkspaceFile workspaceFile = requireFile(filePath);
        if (workspaceFile.getEditor().isModified() && !allowDiscard) {
            throw new IOException("文件已修改: " + workspaceFile.getPath());
        }
        openFiles.remove(workspaceFile.getPath());
        if (workspaceFile.isLoggingEnabled()) {
            loggingService.disable(workspaceFile.getPath());
        }
        if (workspaceFile.getPath().equals(activePath)) {
            activePath = openFiles.isEmpty() ? null : new ArrayList<>(openFiles.keySet()).get(openFiles.size() - 1);
        }
        publishStatus("close", workspaceFile.getPath());
    }

    @Override
    public WorkspaceFile switchActiveFile(String filePath) {
        WorkspaceFile file = requireFile(filePath);
        activePath = file.getPath();
        publishStatus("edit", file.getPath());
        return file;
    }

    @Override
    public Optional<WorkspaceFile> getActiveFile() {
        return activePath == null ? Optional.empty() : Optional.ofNullable(openFiles.get(activePath));
    }

    @Override
    public List<WorkspaceFile> getOpenFiles() {
        return List.copyOf(openFiles.values());
    }

    @Override
    public Editor getActiveEditor() {
        return getActiveFile().map(WorkspaceFile::getEditor)
                .orElseThrow(() -> new IllegalStateException("暂无活动文件"));
    }

    @Override
    public void enableLogging(String filePath) throws IOException {
        WorkspaceFile file = requireFile(filePath);
        file.setLoggingEnabled(true);
        loggingService.enable(file.getPath());
        publishStatus("log-on", file.getPath());
    }

    @Override
    public void disableLogging(String filePath) {
        WorkspaceFile file = requireFile(filePath);
        file.setLoggingEnabled(false);
        loggingService.disable(file.getPath());
        publishStatus("log-off", file.getPath());
    }

    @Override
    public Memento saveState() {
        List<WorkspaceState.Entry> entries = openFiles.values().stream()
                .map(file -> new WorkspaceState.Entry(file.getPath(), file.getEditor().isModified(), file.isLoggingEnabled()))
                .toList();
        WorkspaceState state = new WorkspaceState(activePath, entries);
        return new Memento(state.serialize());
    }

    @Override
    public void loadState(Memento memento) throws IOException {
        if (memento == null || memento.getState() == null) {
            return;
        }
        WorkspaceState state = WorkspaceState.deserialize(memento.getState());
        for (WorkspaceState.Entry entry : state.getEntries()) {
            WorkspaceFile file = loadFile(entry.path().toString());
            file.getEditor().setModified(entry.modified());
            if (entry.loggingEnabled()) {
                enableLogging(entry.path().toString());
            }
        }
        if (state.getActiveFile() != null) {
            Path normalized = normalize(state.getActiveFile().toString());
            if (openFiles.containsKey(normalized)) {
                activePath = normalized;
            }
        }
    }

    @Override
    public Path getStateFilePath() {
        return stateFile;
    }

    private WorkspaceFile requireFile(String filePath) {
        Path path = normalize(filePath);
        WorkspaceFile file = openFiles.get(path);
        if (file == null) {
            throw new IllegalArgumentException("文件未打开: " + filePath);
        }
        return file;
    }

    private Path normalize(String filePath) {
        return Path.of(filePath).toAbsolutePath().normalize();
    }

    private void publishStatus(String command, Path path) {
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("command", command);
        payload.put("file", path);
        eventBus.publish(new Event(EventType.COMMAND_EXECUTED, payload));
    }
}

