package com.texteditor.command;

import com.texteditor.command.commands.AppendCommand;
import com.texteditor.command.commands.DeleteCommand;
import com.texteditor.command.commands.InsertCommand;
import com.texteditor.command.commands.ReplaceCommand;
import com.texteditor.event.Event;
import com.texteditor.event.EventBus;
import com.texteditor.event.EventType;
import com.texteditor.logging.LoggingService;
import com.texteditor.workspace.WorkspaceCaretaker;
import com.texteditor.workspace.Workspace;
import com.texteditor.workspace.WorkspaceFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

/**
 * 命令处理器
 * 
 * <p>负责解析用户输入的命令，将命令分发给相应的模块处理。
 * 支持18个命令：load、save、init、close、edit、editor-list、dir-tree、
 * append、insert、delete、replace、show、undo、redo、log-on、log-off、log-show、exit。
 * 
 * <p>核心职责：
 * <ul>
 *   <li>解析命令和参数（支持带引号的字符串参数）</li>
 *   <li>验证命令参数有效性</li>
 *   <li>调用Workspace、Editor或Logging模块处理命令</li>
 *   <li>管理命令执行流程（通过文件的CommandHistory管理undo/redo）</li>
 *   <li>发布命令执行事件（供LoggingService订阅）</li>
 * </ul>
 * 
 * <p>设计要点：
 * <ul>
 *   <li>每个WorkspaceFile拥有独立的CommandHistory，undo/redo操作从活动文件获取</li>
 *   <li>通过EventBus发布COMMAND_EXECUTED事件，实现与Logging模块的解耦</li>
 * </ul>
 */
public class CommandProcessor {
    private final Workspace workspace;
    private final EventBus eventBus;
    private final LoggingService loggingService;
    private final Scanner scanner;
    private final WorkspaceCaretaker caretaker;

    public CommandProcessor(Workspace workspace,
                            EventBus eventBus,
                            LoggingService loggingService,
                            Scanner scanner,
                            WorkspaceCaretaker caretaker) {
        this.workspace = workspace;
        this.eventBus = eventBus;
        this.loggingService = loggingService;
        this.scanner = scanner;
        this.caretaker = caretaker;
    }

    /**
     * 处理用户输入的命令
     * 
     * @param input 用户输入的原始命令字符串
     * @return true表示继续运行，false表示需要退出程序
     */
    public boolean process(String input) {
        String trimmed = input == null ? "" : input.trim();
        if (trimmed.isEmpty()) {
            return true;
        }
        try {
            // 提取命令名称（第一个单词，不区分大小写）
            String command = trimmed.split("\\s+")[0].toLowerCase(Locale.ROOT);
            switch (command) {
                case "load" -> handleLoad(trimmed.substring(4).trim());
                case "save" -> handleSave(trimmed);
                case "init" -> handleInit(trimmed);
                case "close" -> handleClose(trimmed);
                case "edit" -> handleEdit(trimmed);
                case "editor-list" -> handleEditorList();
                case "dir-tree" -> handleDirTree(trimmed);
                case "append" -> handleAppend(trimmed);
                case "insert" -> handleInsert(trimmed);
                case "delete" -> handleDelete(trimmed);
                case "replace" -> handleReplace(trimmed);
                case "show" -> handleShow(trimmed);
                case "undo" -> handleUndo();
                case "redo" -> handleRedo();
                case "log-on" -> handleLogOn(trimmed);
                case "log-off" -> handleLogOff(trimmed);
                case "log-show" -> handleLogShow(trimmed);
                case "exit" -> {
                    handleExit();
                    return false;
                }
                default -> System.out.println("未知命令: " + command);
            }
        } catch (Exception ex) {
            System.out.println("错误: " + ex.getMessage());
        }
        return true;
    }

    /**
     * 持久化工作区状态到文件
     * 
     * <p>使用Memento模式：
     * <ol>
     *   <li>调用Workspace.saveState()创建WorkspaceMemento</li>
     *   <li>通过WorkspaceCaretaker管理备忘录</li>
     *   <li>将序列化状态写入.editor_workspace文件</li>
     * </ol>
     */
    public void persistWorkspaceState() {
        try {
            // 创建备忘录（Originator创建Memento）
            var memento = workspace.saveState();
            if (memento == null || memento.getSerializedState() == null) {
                return;
            }
            // Caretaker保存备忘录
            caretaker.saveState(memento);
            var latest = caretaker.getLatestState();
            if (latest == null) {
                return;
            }
            // 将序列化状态写入文件
            Path stateFile = workspace.getStateFilePath();
            Files.writeString(stateFile, latest.getSerializedState(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("保存工作区状态失败: " + e.getMessage());
        }
    }

    private void handleLoad(String args) throws IOException {
        if (args.isBlank()) {
            throw new IllegalArgumentException("load 命令需要文件路径");
        }
        workspace.loadFile(args.trim());
        System.out.println("已加载: " + args.trim());
    }

    private void handleSave(String line) throws IOException {
        List<String> tokens = tokenize(line);
        if (tokens.size() == 1) {
            WorkspaceFile active = requireActiveFile();
            workspace.saveFile(active.getPath().toString());
            System.out.println("已保存: " + active.getDisplayName());
        } else if (tokens.get(1).equalsIgnoreCase("all")) {
            workspace.saveAllFiles();
            System.out.println("所有文件已保存");
        } else {
            workspace.saveFile(tokens.get(1));
            System.out.println("已保存: " + tokens.get(1));
        }
    }

    private void handleInit(String line) throws IOException {
        List<String> tokens = tokenize(line);
        if (tokens.size() < 2) {
            throw new IllegalArgumentException("init 命令需要文件路径");
        }
        boolean withLog = tokens.size() > 2 && "with-log".equalsIgnoreCase(tokens.get(2));
        WorkspaceFile created = workspace.initFile(tokens.get(1), withLog);
        System.out.println("已创建缓冲区: " + created.getDisplayName());
    }

    private void handleClose(String line) throws IOException {
        List<String> tokens = tokenize(line);
        WorkspaceFile target;
        if (tokens.size() == 1) {
            target = requireActiveFile();
        } else {
            target = resolveFile(tokens.get(1));
        }
        if (target.getEditor().isModified()) {
            System.out.print("文件已修改，是否保存？(y/n): ");
            String answer = scanner.nextLine().trim().toLowerCase(Locale.ROOT);
            if ("y".equals(answer)) {
                workspace.saveFile(target.getPath().toString());
                workspace.closeFile(target.getPath().toString(), false);
                System.out.println("已保存并关闭: " + target.getDisplayName());
            } else if ("n".equals(answer)) {
                workspace.closeFile(target.getPath().toString(), true);
                System.out.println("已放弃修改并关闭: " + target.getDisplayName());
            } else {
                System.out.println("取消关闭操作");
            }
        } else {
            workspace.closeFile(target.getPath().toString(), true);
            System.out.println("已关闭: " + target.getDisplayName());
        }
    }

    private void handleEdit(String line) {
        List<String> tokens = tokenize(line);
        if (tokens.size() < 2) {
            throw new IllegalArgumentException("edit 命令需要文件路径");
        }
        WorkspaceFile file = workspace.switchActiveFile(tokens.get(1));
        System.out.println("当前文件: " + file.getDisplayName());
    }

    private void handleEditorList() {
        List<WorkspaceFile> files = workspace.getOpenFiles();
        if (files.isEmpty()) {
            System.out.println("暂无打开文件");
            return;
        }
        Optional<WorkspaceFile> active = workspace.getActiveFile();
        for (WorkspaceFile file : files) {
            StringBuilder builder = new StringBuilder();
            if (active.isPresent() && file.getPath().equals(active.get().getPath())) {
                builder.append("* ");
            } else {
                builder.append("  ");
            }
            builder.append(file.getDisplayName());
            if (file.getEditor().isModified()) {
                builder.append(" [modified]");
            }
            if (file.isLoggingEnabled()) {
                builder.append(" [log]");
            }
            System.out.println(builder);
        }
    }

    private void handleDirTree(String line) throws IOException {
        List<String> tokens = tokenize(line);
        Path path = tokens.size() > 1
                ? Path.of(tokens.get(1)).toAbsolutePath().normalize()
                : Path.of("").toAbsolutePath();
        if (!Files.exists(path)) {
            throw new IOException("路径不存在: " + path);
        }
        List<String> result = new ArrayList<>();
        printDir(path, "", true, result, true);
        result.forEach(System.out::println);
    }

    private void handleAppend(String line) {
        WorkspaceFile file = requireActiveFile();
        String text = extractQuotedText(line);
        executeTextCommand(new AppendCommand(file, normalizeText(text)), file);
        System.out.println("已追加一行");
    }

    private void handleInsert(String line) {
        WorkspaceFile file = requireActiveFile();
        List<String> tokens = tokenize(line);
        if (tokens.size() < 3) {
            throw new IllegalArgumentException("insert 命令需要位置和文本");
        }
        LineColumn lc = parseLineColumn(tokens.get(1));
        String text = normalizeText(tokens.get(2));
        executeTextCommand(new InsertCommand(file, lc.line(), lc.column(), text), file);
        System.out.println("已插入文本");
    }

    private void handleDelete(String line) {
        WorkspaceFile file = requireActiveFile();
        List<String> tokens = tokenize(line);
        if (tokens.size() < 3) {
            throw new IllegalArgumentException("delete 命令需要位置和长度");
        }
        LineColumn lc = parseLineColumn(tokens.get(1));
        int len = Integer.parseInt(tokens.get(2));
        executeTextCommand(new DeleteCommand(file, lc.line(), lc.column(), len), file);
        System.out.println("已删除文本");
    }

    private void handleReplace(String line) {
        WorkspaceFile file = requireActiveFile();
        List<String> tokens = tokenize(line);
        if (tokens.size() < 4) {
            throw new IllegalArgumentException("replace 命令需要位置、长度和文本");
        }
        LineColumn lc = parseLineColumn(tokens.get(1));
        int len = Integer.parseInt(tokens.get(2));
        // 空字符串 "" 现在会被 tokenize 正确识别为一个空字符串 token
        String text = normalizeText(tokens.get(3));
        executeTextCommand(new ReplaceCommand(file, lc.line(), lc.column(), len, text), file);
        System.out.println("已替换文本");
    }

    private void handleShow(String line) {
        WorkspaceFile file = requireActiveFile();
        List<String> tokens = tokenize(line);
        Integer start = null;
        Integer end = null;
        if (tokens.size() > 1) {
            String[] parts = tokens.get(1).split(":");
            start = Integer.parseInt(parts[0]);
            if (parts.length > 1) {
                end = Integer.parseInt(parts[1]);
            } else {
                end = start;
            }
        }
        String output = file.getEditor().show(start, end);
        System.out.println(output);
    }

    /**
     * 处理undo命令
     * 
     * <p>从活动文件的CommandHistory执行undo操作。
     * 每个文件拥有独立的undo栈，互不影响。
     */
    private void handleUndo() {
        WorkspaceFile activeFile = requireActiveFile();
        // 从活动文件的CommandHistory获取undo栈
        CommandHistory history = activeFile.getCommandHistory();
        if (history.undo()) {
            System.out.println("已撤销上一条编辑命令");
        } else {
            System.out.println("没有可撤销的命令");
        }
    }

    /**
     * 处理redo命令
     * 
     * <p>从活动文件的CommandHistory执行redo操作。
     * 每个文件拥有独立的redo栈，互不影响。
     */
    private void handleRedo() {
        WorkspaceFile activeFile = requireActiveFile();
        // 从活动文件的CommandHistory获取redo栈
        CommandHistory history = activeFile.getCommandHistory();
        if (history.redo()) {
            System.out.println("已重做上一条撤销命令");
        } else {
            System.out.println("没有可重做的命令");
        }
    }

    private void handleLogOn(String line) throws IOException {
        WorkspaceFile file = resolveOptionalFile(line);
        workspace.enableLogging(file.getPath().toString());
        System.out.println("已开启日志: " + file.getDisplayName());
    }

    private void handleLogOff(String line) {
        WorkspaceFile file = resolveOptionalFile(line);
        workspace.disableLogging(file.getPath().toString());
        System.out.println("已关闭日志: " + file.getDisplayName());
    }

    private void handleLogShow(String line) throws IOException {
        WorkspaceFile file = resolveOptionalFile(line);
        String log = loggingService.readLog(file.getPath());
        System.out.println(log.isBlank() ? "(日志为空)" : log);
    }

    private void handleExit() throws IOException {
        List<WorkspaceFile> modified = workspace.getOpenFiles().stream()
                .filter(f -> f.getEditor().isModified())
                .toList();
        // 逐一提示是否保存每个未保存的文件
        for (WorkspaceFile file : modified) {
            System.out.print("文件已修改，是否保存？(y/n): " + file.getDisplayName() + " ");
            String answer = scanner.nextLine().trim().toLowerCase(Locale.ROOT);
            if ("y".equals(answer)) {
                workspace.saveFile(file.getPath().toString());
                System.out.println("已保存: " + file.getDisplayName());
            } else {
                System.out.println("已放弃: " + file.getDisplayName());
            }
        }
        persistWorkspaceState();
        eventBus.publish(new Event(EventType.SESSION_ENDED, Map.of()));
        System.out.println("已退出程序");
    }

    /**
     * 执行文本编辑命令
     * 
     * <p>执行流程：
     * <ol>
     *   <li>执行命令</li>
     *   <li>将命令记录到文件的CommandHistory（用于undo/redo）</li>
     *   <li>发布COMMAND_EXECUTED事件（供LoggingService订阅记录日志）</li>
     * </ol>
     * 
     * @param command 要执行的命令
     * @param file 关联的工作区文件
     */
    private void executeTextCommand(Command command, WorkspaceFile file) {
        command.execute();
        // 使用文件的独立CommandHistory，确保每个文件的undo/redo互不影响
        file.getCommandHistory().record(command);
        // 发布命令执行事件，供LoggingService订阅
        Map<String, Object> payload = new HashMap<>();
        payload.put("command", command.name());
        payload.put("args", command.args());
        payload.put("file", file.getPath());
        eventBus.publish(new Event(EventType.COMMAND_EXECUTED, payload));
    }

    private WorkspaceFile requireActiveFile() {
        return workspace.getActiveFile().orElseThrow(() -> new IllegalStateException("请先 load 或 init 文件"));
    }

    private WorkspaceFile resolveFile(String input) {
        Path normalized = Path.of(input).toAbsolutePath().normalize();
        return workspace.getOpenFiles().stream()
                .filter(f -> f.getPath().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("文件未打开: " + input));
    }

    private WorkspaceFile resolveOptionalFile(String line) {
        List<String> tokens = tokenize(line);
        if (tokens.size() > 1) {
            return resolveFile(tokens.get(1));
        }
        return requireActiveFile();
    }

    /**
     * 将输入字符串解析为token列表
     * 
     * <p>支持带引号的字符串参数，引号内的内容（包括空字符串）会被作为一个token。
     * 例如："replace 1:1 5 \"\"" 会被解析为 ["replace", "1:1", "5", ""]。
     * 
     * <p>解析规则：
     * <ul>
     *   <li>引号外的空白字符作为分隔符</li>
     *   <li>引号内的内容（包括空白字符和空字符串）作为一个整体token</li>
     *   <li>空字符串""会被正确识别为一个token</li>
     * </ul>
     * 
     * @param input 输入字符串
     * @return token列表
     * @throws IllegalArgumentException 如果引号未正确闭合
     */
    private List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (ch == '"') {
                if (inQuotes) {
                    // 遇到结束引号，将引号内的内容（即使是空的）作为 token 添加
                    // 这允许replace命令使用空字符串""作为替换文本
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                inQuotes = !inQuotes;
                continue;
            }
            if (Character.isWhitespace(ch) && !inQuotes) {
                // 引号外的空白字符作为分隔符
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(ch);
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("缺少结束引号");
        }
        if (current.length() > 0) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private String extractQuotedText(String line) {
        int first = line.indexOf('"');
        int last = line.lastIndexOf('"');
        if (first == -1 || last == -1 || last == first) {
            throw new IllegalArgumentException("缺少文本参数");
        }
        return line.substring(first + 1, last);
    }

    private String normalizeText(String raw) {
        return raw.replace("\\n", "\n");
    }

    private LineColumn parseLineColumn(String token) {
        String[] parts = token.split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("位置参数格式应为 line:col");
        }
        return new LineColumn(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
    }

    private void printDir(Path path, String prefix, boolean last, List<String> lines, boolean root) throws IOException {
        String name = path.getFileName() == null ? path.toString() : path.getFileName().toString();
        String connector = root ? "" : (last ? "└── " : "├── ");
        lines.add(prefix + connector + name);
        if (!Files.isDirectory(path)) {
            return;
        }
        List<Path> children;
        try (var stream = Files.list(path)) {
            children = stream.sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
        }
        for (int i = 0; i < children.size(); i++) {
            Path child = children.get(i);
            boolean childLast = i == children.size() - 1;
            String nextPrefix = root ? "" : prefix + (last ? "    " : "│   ");
            printDir(child, nextPrefix, childLast, lines, false);
        }
    }

    private record LineColumn(int line, int column) {
    }
}

