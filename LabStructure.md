# 软件架构设计
本实验要求实现⼀个基于命令⾏的⽂本编辑器，⽀持同时打开多个⽂本⽂件，提供⼯作区管理、⽇志记录、状态持久化等功能。
**实验重点考察:**
面向对象建模能⼒
模块化设计与依赖管理
设计模式的合理应⽤
自动化测试能⼒
**⽂件编码格式：** 统⼀使⽤UTF-8编码

功能需求上主要涉及三大模块（以及它们实现所需的相应的设计模式）：
(1)工作区模块——建议使用的设计模式：
备忘录模式(Memento)：用于工作区状态的持久化和恢复
观察者模式(Observer)：用于事件通知机制

(2)编辑器模式——建议使用的设计模式：
命令模式 (Command)：实现undo/redo功能
装饰器模式 (Decorator)

(3)日志模块——建议使用的设计模式：
观察者模式 (Observer)：日志模块作为观察者监听命令执⾏事件


以下是我对软件架构设计的初步设计，如果在具体实现过程中有需添加、修改或完善的部分，请你自己添加。


## 1.模块划分
为了实现项目代码以及根据设计模式，我们将功能需求主要划分为以下几个模块：
### 1.1 CommandProcessor (命令处理器)
+ 职责：解析用户输入的命令，将命令分发给相应的模块处理
+ 功能：
  + 解析命令参数
  + 验证命令参数有效性
  + 调用Workspace、Editor或Logging模块处理命令
  + 处理命令执行后的状态更新
  + 通过活动文件的 `CommandHistory` 管理命令历史（每个文件拥有独立的CommandHistory）
+ 关键方法：
  + process(String input) → 处理用户输入的命令
  + persistWorkspaceState() → 持久化工作区状态
  + handleLoad/handleSave/handleAppend等 → 各命令的处理方法
  + handleUndo/handleRedo → 通过活动文件的CommandHistory执行undo/redo

### 1.2 Workspace (工作区)
+ 职责：管理当前会话的全局状态，协调命令与编辑器之间的交互
+ 功能：
  + 管理已打开的文件列表（通过Map<Path, WorkspaceFile>）
  + 管理当前活动文件
  + 管理文件修改状态
  + 管理日志开关状态
  + 处理文件加载/保存/关闭等操作
  + 状态持久化与恢复（通过备忘录模式）
+ 关键方法：
  + loadFile(String filePath) → 返回WorkspaceFile
  + initFile(String filePath, boolean withLog) → 创建新缓冲区
  + saveFile(String filePath)
  + saveAllFiles()
  + closeFile(String filePath, boolean forceSave)
  + switchActiveFile(String filePath) → 返回WorkspaceFile
  + getActiveFile() → 返回Optional<WorkspaceFile>
  + saveState() → 返回WorkspaceMemento对象
  + loadState(WorkspaceMemento memento)
  + serializeState() / deserializeState() → 私有方法，负责状态序列化

### 1.3 Editor (编辑器)
+ 职责：负责具体的文本编辑操作
+ 功能：
  + 使用行数组(List<String>)存储文本
  + 实现基本文本编辑操作（append, insert, delete, replace）
  + 实现文本显示操作（show）
  + 标记文件修改状态
  + 提供快照和恢复功能（用于undo/redo）
  + 不直接管理undo/redo历史（由CommandHistory负责）

+ 关键方法：
  + append(String text)
  + insert(int line, int column, String text)
  + delete(int line, int column, int length)
  + replace(int line, int column, int length, String text)
  + show(Integer startLine, Integer endLine) → 返回格式化字符串
  + isModified()
  + setModified(boolean modified)
  + snapshot() → 返回List<String>内容列表
  + restore(List<String> lines) → 恢复内容

### 1.4  Logging (日志模块)
+ 职责：记录每一次命令执行，包括执行的时间戳
+ 功能：
  + 实现Observer接口，订阅COMMAND_EXECUTED事件
  + 记录命令执行日志（通过EventBus订阅事件）
  + 自动识别`# log`标记的文件（由Workspace处理）
  + 持久化日志到`.filename.log`文件
  + 提供日志查看功能
  + 支持会话划分（每次启动新会话）
+ 关键方法：
  + update(Event event) → Observer接口方法，处理事件
  + enable(Path file) → 启用文件日志
  + disable(Path file) → 禁用文件日志
  + readLog(Path file) → 返回日志内容字符串
  + resolveLogPath(Path file) → 解析日志文件路径

### 1.5 EventBus (事件总线)
+ 职责：作为事件发布/订阅的中心，实现模块间解耦
+ 功能：
  + 发布事件（如文件修改、命令执行等）
  + 订阅事件（如日志模块订阅命令执行事件）
  + 事件分发
+ 关键方法：
  + publish(Event event)
  + subscribe(EventType type, Observer observer)
  + unsubscribe(EventType type, Observer observer)
+ 实现类：
  + SimpleEventBus → 使用Map<EventType, List<Observer>>管理订阅关系

### 1.6 CommandHistory (命令历史)
+ 职责：管理undo/redo历史（每个WorkspaceFile拥有独立的CommandHistory实例）
+ 功能：
  + 存储命令历史（使用Deque实现栈结构）
  + 实现undo/redo功能
  + 管理命令的执行和撤销
  + 只记录可撤销的命令（通过isUndoable()判断）
  + **关键点：** 每个WorkspaceFile都有自己独立的CommandHistory，确保不同文件的undo/redo操作互不影响
+ 关键方法：
  + record(Command command) → 记录命令到undo栈
  + undo() → 撤销上一条命令，返回boolean
  + redo() → 重做上一条撤销的命令，返回boolean
  + clear() → 清空历史栈

### 1.7 WorkspaceMemento (备忘录)
+ 职责：封装工作区状态的序列化字符串（标准备忘录模式）
+ 功能：
  + 仅保存序列化后的状态字符串
  + 不暴露WorkspaceImpl的内部实现细节
+ 关键方法：
  + getSerializedState() → 返回状态字符串

### 1.8 WorkspaceCaretaker (备忘录管理者)
+ 职责：管理WorkspaceMemento的保存和提供（标准备忘录模式）
+ 功能：
  + 保存备忘录历史
  + 提供最新状态
  + 支持状态回退（可选）
+ 关键方法：
  + saveState(WorkspaceMemento memento) → 保存备忘录
  + getLatestState() → 获取最新状态
  + popPreviousState() → 弹出上一个状态（可选）

### 1.9 WorkspaceState (工作区状态)
+ 职责：工作区状态的序列化和反序列化
+ 功能：
  + 将工作区状态序列化为字符串
  + 从字符串反序列化为工作区状态
+ 关键方法：
  + serialize() → 返回序列化字符串
  + deserialize(String raw) → 静态方法，反序列化


## 2.接口与类设计
我目前设计的接口或类如下，如果需要新的接口或类请你自己添加。
### 2.1 事件类
```java
public class Event {
    private final EventType type;
    private final Instant timestamp;
    private final Map<String, Object> payload;
    
    public Event(EventType type, Map<String, Object> payload);
    public EventType getType();
    public Instant getTimestamp();
    public Map<String, Object> getPayload();
    public <T> T get(String key, Class<T> clazz);
}
```
### 2.2 观察者接口(Observer)
```java
public interface Observer {
    void update(Event event);
}
```
### 2.3 命令接口(Command)
```java
public interface Command {
    void execute();
    void undo();
    boolean isUndoable();
    String name();
    String args();
}
```
### 2.4 工作区接口
```java
public interface Workspace {
    WorkspaceFile loadFile(String filePath) throws IOException;
    WorkspaceFile initFile(String filePath, boolean withLog) throws IOException;
    void saveFile(String filePath) throws IOException;
    void saveAllFiles() throws IOException;
    void closeFile(String filePath, boolean forceSave) throws IOException;
    WorkspaceFile switchActiveFile(String filePath);
    Optional<WorkspaceFile> getActiveFile();
    List<WorkspaceFile> getOpenFiles();
    Editor getActiveEditor();
    void enableLogging(String filePath) throws IOException;
    void disableLogging(String filePath);
    WorkspaceMemento saveState();
    void loadState(WorkspaceMemento memento) throws IOException;
    Path getStateFilePath();
}
```
### 2.5 编辑器接口（Editor）
```java
public interface Editor {
    void append(String text);
    void insert(int line, int column, String text);
    void delete(int line, int column, int length);
    void replace(int line, int column, int length, String text);
    String show(Integer startLine, Integer endLine);
    boolean isModified();
    void setModified(boolean modified);
    List<String> snapshot();
    void restore(List<String> lines);
}
```
### 2.6 事件总线接口（EventBus）
```java
public interface EventBus {
    void publish(Event event);
    void subscribe(EventType type, Observer observer);
    void unsubscribe(EventType type, Observer observer);
}
```

### 2.7 事件类型枚举（EventType）
```java
public enum EventType {
    COMMAND_EXECUTED,
    SESSION_STARTED,
    SESSION_ENDED
}
```
### 2.8 备忘录类（WorkspaceMemento）
```java
public class WorkspaceMemento {
    private final String serializedState;
    
    public WorkspaceMemento(String serializedState) {
        this.serializedState = serializedState;
    }
    
    public String getSerializedState() {
        return serializedState;
    }
}
```

### 2.9 备忘录管理者（WorkspaceCaretaker）
```java
public class WorkspaceCaretaker {
    private final List<WorkspaceMemento> history = new ArrayList<>();
    
    public void saveState(WorkspaceMemento memento);
    public WorkspaceMemento getLatestState();
    public WorkspaceMemento popPreviousState();
}
```

### 2.10 工作区文件封装（WorkspaceFile）
```java
public class WorkspaceFile {
    private final Path path;
    private final Editor editor;
    private final CommandHistory commandHistory;  // 每个文件拥有独立的命令历史
    private boolean loggingEnabled;
    
    public WorkspaceFile(Path path, Editor editor) {
        this.path = path;
        this.editor = editor;
        this.commandHistory = new CommandHistory();  // 每个文件创建时初始化独立的CommandHistory
    }
    
    // getter/setter 方法
    public CommandHistory getCommandHistory();
}
```

### 2.11 工作区状态（WorkspaceState）
```java
public class WorkspaceState {
    private final Path activeFile;
    private final List<Entry> entries;
    
    public String serialize();
    public static WorkspaceState deserialize(String raw);
    
    public record Entry(Path path, boolean modified, boolean loggingEnabled) {}
}
```

## 3.设计模式应用
### 3.1 工作区模块
+ 备忘录模式 (Memento)：
  + `WorkspaceMemento` 类用于保存工作区状态（仅封装序列化后的状态字符串）
  + `WorkspaceImpl` 作为发起人（Originator），负责创建和恢复状态
    + `saveState()` 方法调用 `serializeState()` 将内部状态序列化，返回 `WorkspaceMemento`
    + `loadState(WorkspaceMemento)` 方法从备忘录中恢复状态
  + `WorkspaceCaretaker` 作为管理者（Caretaker），负责保存和管理备忘录
  + `WorkspaceState` 用于状态序列化和反序列化
  + 用于实现工作区状态的持久化和恢复
  + **关键点：** 备忘录只保存工作区状态（文件列表、活动文件、日志开关状态等），不包含undo/redo历史
+ 观察者模式 (Observer)：
  + `EventBus` 作为事件总线，发布状态变化事件
  + `LoggingService` 作为观察者订阅 `COMMAND_EXECUTED` 事件
  + `WorkspaceImpl` 在操作后通过 `publishStatus()` 发布事件
  + 实现了模块间的解耦和事件通知机制

### 3.2 编辑器模块 (Editor)
+ 命令模式 (Command)：
  + `Command` 接口定义命令的执行和撤销方法，以及 `isUndoable()`, `name()`, `args()` 方法
  + `AbstractTextCommand` 作为抽象基类，提供快照和恢复机制
  + `AppendCommand`, `InsertCommand`, `DeleteCommand`, `ReplaceCommand` 等具体命令实现
  + `CommandHistory` 管理命令历史栈，实现undo/redo功能
  + **关键点：** 每个 `WorkspaceFile` 拥有独立的 `CommandHistory` 实例，确保不同文件的undo/redo操作完全独立，互不影响
  + 用于实现文本编辑操作的undo/redo功能
+ 装饰器模式 (Decorator)：
  + `EditorDecorator` 作为装饰器基类，包装 `Editor` 接口
  + `NormalizedEditorDecorator` 作为具体装饰器，统一换行符处理
  + 用于扩展编辑器功能而不修改原有代码
  + **关键点：** 装饰器模式便于未来扩展（如XML编辑器），当前用于文本规范化，不修改Editor接口

### 3.3 日志模块 (Logging)
+ 观察者模式 (Observer)：
  + `LoggingService` 实现 `Observer` 接口，作为观察者订阅 `COMMAND_EXECUTED` 事件
  + `EventBus` 发布命令执行事件
  + `LoggingService.update(Event event)` 方法处理事件，将命令记录到 `.filename.log` 文件
  + 用于实现日志记录功能


## 4.依赖关系
+ CommandProcessor 依赖于：
  + `Workspace`：处理工作区相关命令（load, save, init, close, edit等）
  + `WorkspaceFile`：通过活动文件获取其 `CommandHistory`（不再直接依赖全局CommandHistory）
  + `EventBus`：发布命令执行事件
  + `LoggingService`：处理日志相关命令（log-on, log-off, log-show）
  + `WorkspaceCaretaker`：管理备忘录的保存和恢复
+ WorkspaceImpl 依赖于：
  + `EventBus`：发布状态变化事件（通过 `publishStatus()` 方法）
  + `LoggingService`：启用/禁用文件日志
  + `WorkspaceMemento`：用于状态持久化（备忘录对象）
  + `WorkspaceState`：状态序列化和反序列化
  + `Editor`：通过 `WorkspaceFile` 封装编辑器实例
  + `CommandHistory`：通过 `WorkspaceFile` 间接依赖，每个文件拥有独立的CommandHistory
+ Editor (TextEditor) 依赖于：
  + 无外部依赖（纯数据操作）
+ EditorDecorator 依赖于：
  + `Editor`：包装编辑器实例
+ WorkspaceFile 依赖于：
  + `Editor`：封装编辑器实例
  + `CommandHistory`：每个文件拥有独立的命令历史实例
+ CommandHistory 依赖于：
  + `Command`：管理命令历史栈
+ LoggingService 依赖于：
  + `EventBus`：订阅 `COMMAND_EXECUTED` 事件
  + `Observer`：实现观察者接口
+ EventBus (SimpleEventBus) 依赖于：
  + `Event`：事件对象
  + `EventType`：事件类型枚举
  + `Observer`：观察者接口


基于我的架构设计，项目代码仓库的结构应该如下所示：
```bash
Soft_Design_lab/
├── demo/                          # Maven 项目模块
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/
│   │   │   │       └── texteditor/
│   │   │   │           ├── command/
│   │   │   │           │   ├── Command.java
│   │   │   │           │   ├── CommandProcessor.java
│   │   │   │           │   ├── CommandHistory.java
│   │   │   │           │   ├── AbstractTextCommand.java
│   │   │   │           │   └── commands/
│   │   │   │           │       ├── AppendCommand.java
│   │   │   │           │       ├── InsertCommand.java
│   │   │   │           │       ├── DeleteCommand.java
│   │   │   │           │       └── ReplaceCommand.java
│   │   │   │           ├── workspace/
│   │   │   │           │   ├── Workspace.java
│   │   │   │           │   ├── WorkspaceImpl.java
│   │   │   │           │   ├── WorkspaceMemento.java
│   │   │   │           │   ├── WorkspaceCaretaker.java
│   │   │   │           │   ├── WorkspaceFile.java
│   │   │   │           │   └── WorkspaceState.java
│   │   │   │           ├── editor/
│   │   │   │           │   ├── Editor.java
│   │   │   │           │   ├── TextEditor.java
│   │   │   │           │   ├── EditorDecorator.java
│   │   │   │           │   └── NormalizedEditorDecorator.java
│   │   │   │           ├── logging/
│   │   │   │           │   └── LoggingService.java
│   │   │   │           ├── event/
│   │   │   │           │   ├── Event.java
│   │   │   │           │   ├── EventBus.java
│   │   │   │           │   ├── EventType.java
│   │   │   │           │   ├── Observer.java
│   │   │   │           │   └── SimpleEventBus.java
│   │   │   │           └── Main.java
│   │   │   └── resources/
│   │   └── test/
│   │       └── java/
│   │           └── com/
│   │               └── texteditor/
│   │                   ├── command/
│   │                   │   └── CommandHistoryTest.java
│   │                   ├── workspace/
│   │                   │   └── WorkspaceImplTest.java
│   │                   ├── editor/
│   │                   │   └── TextEditorTest.java
│   │                   ├── logging/
│   │                   │   └── LoggingServiceTest.java
│   │                   └── support/
│   │                       └── ConsoleLoggingExtension.java
│   └── pom.xml
├── README.md                       # 项目运行说明文档
├── TESTING.md                      # 测试文档
└── LabStructure.md                 # 软件架构设计文档
```