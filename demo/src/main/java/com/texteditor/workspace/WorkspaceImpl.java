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

/**
 * 工作区实现类（Memento模式的Originator）
 * 
 * <p>管理当前会话的全局状态，包括：
 * <ul>
 *   <li>已打开的文件列表（Map<Path, WorkspaceFile>）</li>
 *   <li>当前活动文件（activePath）</li>
 *   <li>最近使用的文件列表（recentFiles，用于close后切换）</li>
 *   <li>文件修改状态（通过Editor.isModified()管理）</li>
 *   <li>日志开关状态（通过WorkspaceFile.isLoggingEnabled()管理）</li>
 * </ul>
 * 
 * <p>设计模式应用：
 * <ul>
 *   <li>Memento模式：作为Originator，负责创建和恢复WorkspaceMemento</li>
 *   <li>Observer模式：通过EventBus发布事件，供LoggingService等模块订阅</li>
 * </ul>
 * 
 * <p>核心功能：
 * <ul>
 *   <li>文件管理：load、save、init、close、switchActiveFile</li>
 *   <li>状态持久化：saveState()创建备忘录，loadState()恢复状态</li>
 *   <li>最近使用文件：维护recentFiles列表，close后自动切换到最近使用的文件</li>
 * </ul>
 */
public class WorkspaceImpl implements Workspace {
    /** 已打开的文件映射表（Path -> WorkspaceFile） */
    private final Map<Path, WorkspaceFile> openFiles = new LinkedHashMap<>();
    /** 事件总线（用于发布事件） */
    private final EventBus eventBus;
    /** 日志服务 */
    private final LoggingService loggingService;
    /** 状态持久化文件路径 */
    private final Path stateFile;
    /** 当前活动文件路径 */
    private Path activePath;
    /** 最近使用的文件列表（用于close后切换，最后使用的文件在列表末尾） */
    private final List<Path> recentFiles = new ArrayList<>();

    public WorkspaceImpl(EventBus eventBus, LoggingService loggingService, Path stateFile) {
        this.eventBus = eventBus;
        this.loggingService = loggingService;
        this.stateFile = stateFile;
    }

    public WorkspaceImpl(EventBus eventBus, LoggingService loggingService) {
        this(eventBus, loggingService, Path.of(".editor_workspace"));
    }

    /**
     * 加载文件
     * 
     * <p>如果文件已打开，直接返回并切换为活动文件。
     * 如果文件不存在，创建空缓冲区并标记为已修改。
     * 如果文件第一行是"# log"，自动启用日志。
     * 
     * @param filePath 文件路径
     * @return WorkspaceFile实例
     * @throws IOException 如果文件读取失败
     */
    @Override
    public WorkspaceFile loadFile(String filePath) throws IOException {
        Path path = normalize(filePath);
        WorkspaceFile existing = openFiles.get(path);
        if (existing != null) {
            // 文件已打开，切换为活动文件
            activePath = path;
            updateRecentFiles(path);
            return existing;
        }
        // 读取文件内容（如果文件不存在，创建空列表）
        List<String> lines = Files.exists(path)
                ? Files.readAllLines(path, StandardCharsets.UTF_8)
                : new ArrayList<>();
        // 使用装饰器模式包装编辑器（NormalizedEditorDecorator用于换行符规范化）
        Editor editor = new NormalizedEditorDecorator(new TextEditor(lines));
        if (!Files.exists(path)) {
            // 文件不存在，标记为已修改
            editor.setModified(true);
        }
        WorkspaceFile workspaceFile = new WorkspaceFile(path, editor);
        openFiles.put(path, workspaceFile);
        activePath = path;
        updateRecentFiles(path);
        // 检查是否包含日志标记
        if (!lines.isEmpty() && lines.get(0).trim().equals("# log")) {
            workspaceFile.setLoggingEnabled(true);
            loggingService.enable(path);
        }
        publishStatus("load", path);
        return workspaceFile;
    }

    /**
     * 创建新缓冲区
     * 
     * <p>创建新的空文件缓冲区，并标记为已修改。
     * 如果指定withLog，会在第一行添加"# log"标记并启用日志。
     * 
     * @param filePath 文件路径（必须不存在）
     * @param withLog 是否启用日志
     * @return WorkspaceFile实例
     * @throws IOException 如果文件已存在
     */
    @Override
    public WorkspaceFile initFile(String filePath, boolean withLog) throws IOException {
        Path path = normalize(filePath);
        if (Files.exists(path)) {
            throw new IOException("文件已存在: " + path);
        }
        Editor editor = new NormalizedEditorDecorator(new TextEditor());
        if (withLog) {
            // 添加日志标记
            editor.append("# log");
        }
        // 新创建的缓冲区标记为已修改
        editor.setModified(true);
        WorkspaceFile workspaceFile = new WorkspaceFile(path, editor);
        openFiles.put(path, workspaceFile);
        activePath = path;
        updateRecentFiles(path);
        if (withLog) {
            workspaceFile.setLoggingEnabled(true);
            loggingService.enable(path);
        }
        publishStatus("init", path);
        return workspaceFile;
    }

    @Override
    public void saveFile(String filePath) throws IOException {
        // 如果指定了路径，尝试查找已打开的文件
        // 如果找不到，可能是新路径，需要从活动文件保存到新路径
        Path targetPath = normalize(filePath);
        WorkspaceFile workspaceFile;
        
        // 尝试通过路径查找已打开的文件
        WorkspaceFile found = openFiles.get(targetPath);
        if (found != null) {
            // 找到了，保存到该文件的路径
            workspaceFile = found;
            targetPath = workspaceFile.getPath();
        } else {
            // 没找到，可能是保存到新路径，使用当前活动文件
            if (activePath == null) {
                throw new IllegalArgumentException("没有活动文件，无法保存");
            }
            workspaceFile = openFiles.get(activePath);
            if (workspaceFile == null) {
                throw new IllegalArgumentException("活动文件不存在");
            }
            // 更新文件路径到新路径
            Path oldPath = workspaceFile.getPath();
            openFiles.remove(oldPath);
            workspaceFile.setPath(targetPath);
            openFiles.put(targetPath, workspaceFile);
            // 如果旧路径是活动路径，更新活动路径
            if (oldPath.equals(activePath)) {
                activePath = targetPath;
            }
        }
        
        List<String> lines = workspaceFile.getEditor().snapshot();
        if (targetPath.getParent() != null) {
            Files.createDirectories(targetPath.getParent());
        }
        Files.write(targetPath, lines, StandardCharsets.UTF_8);
        workspaceFile.getEditor().setModified(false);
        publishStatus("save", targetPath);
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
        Path closedPath = workspaceFile.getPath();
        openFiles.remove(closedPath);
        if (workspaceFile.isLoggingEnabled()) {
            loggingService.disable(workspaceFile.getPath());
        }
        // 从最近使用列表中移除被关闭的文件
        recentFiles.remove(closedPath);
        // 如果关闭的是活动文件，切换到最近使用的文件
        if (closedPath.equals(activePath)) {
            if (recentFiles.isEmpty()) {
                activePath = openFiles.isEmpty() ? null : new ArrayList<>(openFiles.keySet()).get(openFiles.size() - 1);
            } else {
                // 切换到最近使用列表中的最后一个文件（最近通过 load/edit 切换到的）
                activePath = recentFiles.get(recentFiles.size() - 1);
            }
        }
        publishStatus("close", workspaceFile.getPath());
    }

    @Override
    public WorkspaceFile switchActiveFile(String filePath) {
        WorkspaceFile file = requireFile(filePath);
        activePath = file.getPath();
        updateRecentFiles(file.getPath());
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

    /**
     * 保存工作区状态（Memento模式的Originator.createMemento()）
     * 
     * <p>将当前工作区状态序列化为字符串，封装为WorkspaceMemento对象。
     * 
     * @return WorkspaceMemento对象，包含序列化后的状态
     */
    @Override
    public WorkspaceMemento saveState() {
        String serialized = serializeState();
        return new WorkspaceMemento(serialized);
    }

    /**
     * 恢复工作区状态（Memento模式的Originator.restoreMemento()）
     * 
     * <p>从WorkspaceMemento中读取序列化状态，反序列化并恢复工作区状态。
     * 
     * @param memento 包含序列化状态的WorkspaceMemento对象
     * @throws IOException 如果反序列化或文件加载失败
     */
    @Override
    public void loadState(WorkspaceMemento memento) throws IOException {
        if (memento == null || memento.getSerializedState() == null) {
            return;
        }
        WorkspaceState state = deserializeState(memento.getSerializedState());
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

    /**
     * 更新最近使用的文件列表
     * 
     * <p>将指定文件移到列表末尾（如果已存在则先移除再添加）。
     * 列表末尾的文件是最近使用的文件，用于close后切换活动文件。
     * 
     * <p>调用时机：
     * <ul>
     *   <li>loadFile() - 加载文件时</li>
     *   <li>initFile() - 创建新缓冲区时</li>
     *   <li>switchActiveFile() - 切换活动文件时</li>
     * </ul>
     * 
     * @param path 文件路径
     */
    private void updateRecentFiles(Path path) {
        // 如果文件已在列表中，先移除
        recentFiles.remove(path);
        // 添加到列表末尾（最近使用的文件）
        recentFiles.add(path);
    }

    private void publishStatus(String command, Path path) {
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("command", command);
        payload.put("file", path);
        eventBus.publish(new Event(EventType.COMMAND_EXECUTED, payload));
    }

    /**
     * 仅在 WorkspaceImpl 内部使用，将当前 openFiles/activePath 等状态序列化为字符串。
     */
    private String serializeState() {
        List<WorkspaceState.Entry> entries = openFiles.values().stream()
                .map(file -> new WorkspaceState.Entry(file.getPath(), file.getEditor().isModified(), file.isLoggingEnabled()))
                .toList();
        WorkspaceState state = new WorkspaceState(activePath, entries);
        return state.serialize();
    }

    /**
     * 仅在 WorkspaceImpl 内部使用，根据序列化字符串还原 WorkspaceState。
     */
    private WorkspaceState deserializeState(String serialized) {
        return WorkspaceState.deserialize(serialized);
    }
}

