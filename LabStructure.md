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
+ 关键方法：
  + executeCommand(String command)
  + parseCommand(String input)

### 1.2 Workspace (工作区)
+ 职责：管理当前会话的全局状态，协调命令与编辑器之间的交互
+ 功能：
  + 管理已打开的文件列表
  + 管理当前活动文件
  + 管理文件修改状态
  + 管理日志开关状态
  + 处理文件加载/保存/关闭等操作
  + 状态持久化与恢复
+ 关键方法：
  + loadFile(String filePath)
  + saveFile(String filePath)
  + saveAllFiles()
  + closeFile(String filePath)
  + switchActiveFile(String filePath)
  + saveState()→ 返回Memento对象
  + loadState(Memento memento)

### 1.3 Editor (编辑器)
+ 职责：负责具体的文本编辑操作
+ 功能：
  + 使用行数组(List)存储文本
  + 实现基本文本编辑操作（append, insert, delete, replace）
  + 实现文本显示操作（show）
  + 标记文件修改状态
  + 不直接管理undo/redo历史（由CommandHistory负责）

+ 关键方法：
  + append(String text)
  + insert(int line, int col, String text)
  + delete(int line, int col, int len)
  + replace(int line, int col, int len, String text)
  + show(int startLine, int endLine)
  + isModified()
  + setModified(boolean modified)
  + getContent() → 返回内容列表

### 1.4  Logging (日志模块)
+ 职责：记录每一次命令执行，包括执行的时间戳
+ 功能：
  + 记录命令执行日志（通过EventBus订阅事件）
  + 自动识别`# log`标记的文件
  + 持久化日志到`.filename.log`文件
  + 提供日志查看功能
+ 关键方法：
  + logCommand(String command, String parameters, long timestamp)
  + enableLogging(String filePath)
  + disableLogging(String filePath)
  + getLog(String filePath) → 返回日志内容

### 1.5 EventBus (事件总线)
+ 职责：作为事件发布/订阅的中心，实现模块间解耦
+ 功能：
  + 发布事件（如文件修改、命令执行等）
  + 订阅事件（如日志模块订阅命令执行事件）
  + 事件分发
+ 关键方法：
  + publish(Event event)
  + subscribe(String eventType, Observer observer)
  + unsubscribe(String eventType, Observer observer)

### 1.6 CommandHistory (命令历史)
+ 职责：管理undo/redo历史
+ 功能：
  + 存储命令历史
  + 实现undo/redo功能
  + 管理命令的执行和撤销
+ 关键方法：
  + addCommand(Command command)
  + undo()
  + redo()
  + clear()

### 1.7 Memento (备忘录)
+ 职责：用于保存和恢复工作区状态
+ 功能：
  + 保存工作区状态（序列化为字符串或字节流）
  + 恢复工作区状态（反序列化）
+ 关键方法：
  + getState() → 返回状态字符串
  + setState(String state) → 设置状态字符串


## 2.接口与类设计
我目前设计的接口或类如下，如果需要新的接口或类请你自己添加。
### 2.1 事件类
```java
public class Event{
  //具体代码实现过程中添加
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
}
```
### 2.4 工作区接口
```java
public interface Workspace {
    void loadFile(String filePath);
    void saveFile(String filePath);
    void saveAllFiles();
    void closeFile(String filePath);
    void switchActiveFile(String filePath);
    Editor getActiveEditor();
    List<Editor> getFileList();
    void enableLogging(String filePath);
    void disableLogging(String filePath);
    Memento saveState();
    void loadState(Memento memento);
}
```
### 2.5 编辑器接口（Editor）
```java
public interface Editor {
    void append(String text);
    void insert(int line, int col, String text);
    void delete(int line, int col, int len);
    void replace(int line, int col, int len, String text);
    String show(int startLine, int endLine);
    boolean isModified();
    void setModified(boolean modified);
    List<String> getContent();
}
```
### 2.6 事件总线接口（EventBus）
```java
public interface EventBus {
    void publish(Event event);
    void subscribe(String eventType, Observer observer);
    void unsubscribe(String eventType, Observer observer);
}
```
### 2.7 备忘录类(Memento)
```java
public class Memento {
    private String state;
    
    public Memento(String state) {
        this.state = state;
    }
    
    public String getState() {
        return state;
    }
    
    public void setState(String state) {
        this.state = state;
    }
}
```

## 3.设计模式应用
### 3.1 工作区模块
+ 备忘录模式 (Memento)：
  + Memento 类用于保存工作区状态
  + Workspace 使用 Memento 保存和恢复状态
  + 用于实现工作区状态的持久化和恢复
  + **关键点：** Memento只保存工作区状态（文件列表、活动文件、日志开关状态等），不包含undo/redo历史
+ 观察者模式 (Observer)：
  + EventBus 作为事件总线，发布状态变化事件
  + Logging 作为观察者订阅事件
  + Workspace作为观察者订阅文件修改事件
  + 实现了模块间的解耦和事件通知机制

### 3.2 编辑器模块 (Editor)
+ 命令模式 (Command)：
  + Command 接口定义命令的执行和撤销方法
  + AppendCommand, InsertCommand 等具体命令实现
  + CommandHistory 管理命令历史，实现undo/redo功能
  + 用于实现文本编辑操作的undo/redo功能
+ 装饰器模式 (Decorator)：
  + EditorDecorator 作为装饰器基类
  + LoggingEditorDecorator 添加日志功能的装饰器
  + 用于扩展编辑器功能而不修改原有代码
  + **关键点：** 装饰器模式用于添加日志功能，但不修改Editor接口

### 3.3 日志模块 (Logging)
+ 观察者模式 (Observer)：
  + Logging 作为观察者订阅命令执行事件
  + EventBus 发布命令执行事件
  + 用于实现日志记录功能


## 4.依赖关系
我目前只想到的详细依赖关系，具体实现时如果有新的模块需要依赖其他模块，请你自己添加。
+ CommandProcessor 依赖于：
  + Workspace：处理工作区相关命令
  + Editor：处理编辑相关命令
  + Logging：处理日志相关命令
  + CommandHistory（管理undo/redo）
+ Workspace 依赖于：
  + EventBus：发布状态变化事件
  + Memento：用于状态持久化
+ Editor 依赖于：
  + EventBus：发布编辑操作事件
+ Logging 依赖于：
  + EventBus：订阅命令执行事件
CommandHistory 依赖于：
  + Command：管理命令历史


基于我的架构设计，项目代码仓库的结构应该如下所示：
```bash
text-editor/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── texteditor/
│   │   │           ├── command/
│   │   │           │   ├── Command.java
│   │   │           │   ├── CommandProcessor.java
│   │   │           │   ├── CommandHistory.java
│   │   │           │   ├── CommandFactory.java
│   │   │           │   └── commands/
│   │   │           │       ├── OpenCommand.java
│   │   │           │       ├── SaveCommand.java
│   │   │           │       ├── SaveAsCommand.java
│   │   │           │       ├── CloseCommand.java
│   │   │           │       ├── SwitchCommand.java
│   │   │           │       ├── AppendCommand.java
│   │   │           │       ├── InsertCommand.java
│   │   │           │       ├── DeleteCommand.java
│   │   │           │       ├── ReplaceCommand.java
│   │   │           │       ├── ShowCommand.java
│   │   │           │       ├── UndoCommand.java
│   │   │           │       ├── RedoCommand.java
│   │   │           │       ├── LogCommand.java
│   │   │           │       ├── NoLogCommand.java
│   │   │           │       ├── StatusCommand.java
│   │   │           │       ├── QuitCommand.java
│   │   │           │       ├── HelpCommand.java
│   │   │           │       └── ListCommand.java
│   │   │           ├── workspace/
│   │   │           │   ├── Workspace.java
│   │   │           │   ├── WorkspaceImpl.java
│   │   │           │   ├── Memento.java
│   │   │           │   └── WorkspaceInterface.java
│   │   │           ├── editor/
│   │   │           │   ├── Editor.java
│   │   │           │   ├── EditorImpl.java
│   │   │           │   ├── LoggingEditorDecorator.java
│   │   │           │   └── EditorInterface.java
│   │   │           ├── logging/
│   │   │           │   ├── Logging.java
│   │   │           │   └── LoggingImpl.java
│   │   │           ├── eventbus/
│   │   │           │   ├── EventBus.java
│   │   │           │   └── EventBusImpl.java
│   │   │           └── Main.java
│   │   └── resources/
│   │       └── log4j.properties
│   └── test/
│       └── java/
│           └── com/
│               └── texteditor/
│                   ├── command/
│                   ├── workspace/
│                   ├── editor/
│                   └── ...
├── pom.xml
├── README.md
└── LICENSE
```