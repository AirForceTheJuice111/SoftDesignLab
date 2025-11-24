# 架构设计文档

## 1. 系统架构

### 1.1 模块划分图
![alt text](image.png)

### 1.2 模块职责说明

#### 1.2.1 用户交互层

**Main（程序入口）**
- 初始化核心组件（EventBus、LoggingService、Workspace、WorkspaceCaretaker）
- 恢复工作区状态（从 `.editor_workspace` 文件）
- 启动命令处理循环
- 退出时持久化工作区状态

**CommandProcessor（命令处理器）**
- 解析用户输入的命令（支持18个命令）
- 验证命令参数有效性
- 调用相应模块处理命令
- 管理命令执行流程（通过文件的CommandHistory管理undo/redo）
- 发布命令执行事件（供LoggingService订阅）

#### 1.2.2 工作区模块

**Workspace / WorkspaceImpl（工作区接口/实现）**
- 管理已打开的文件列表（Map<Path, WorkspaceFile>）
- 管理当前活动文件
- 管理文件修改状态和日志开关状态
- 处理文件加载/保存/关闭等操作
- 状态持久化与恢复（Memento模式的Originator角色）
- 维护最近使用文件列表（用于close后切换）

**WorkspaceFile（工作区文件封装）**
- 封装一个打开文件的完整状态
- 包含文件路径、编辑器实例、独立的CommandHistory、日志开关状态
- **特色设计**：每个WorkspaceFile拥有独立的CommandHistory，确保不同文件的undo/redo互不影响

**WorkspaceMemento（备忘录）**
- 封装工作区状态的序列化字符串
- 不暴露WorkspaceImpl的内部实现细节
- 符合标准Memento模式设计

**WorkspaceCaretaker（备忘录管理者）**
- 管理WorkspaceMemento的保存和提供
- 符合标准Memento模式的Caretaker角色

**WorkspaceState（工作区状态）**
- 工作区状态的序列化和反序列化
- 包含文件列表、活动文件、修改状态、日志开关状态

#### 1.2.3 编辑器模块

**Editor / TextEditor（编辑器接口/实现）**
- 使用行数组（List<String>）存储文本
- 实现基本文本编辑操作（append、insert、delete、replace）
- 实现文本显示操作（show）
- 标记文件修改状态
- 提供快照和恢复功能（用于undo/redo）

**EditorDecorator / NormalizedEditorDecorator（装饰器）**
- 装饰器模式实现，扩展编辑器功能
- NormalizedEditorDecorator统一换行符处理（\r\n、\r转换为\n）
- **特色设计**：便于未来扩展（如XML编辑器），不修改Editor接口

#### 1.2.4 命令模块

**Command / AbstractTextCommand（命令接口/抽象基类）**
- Command接口定义命令的执行和撤销方法
- AbstractTextCommand提供快照和恢复机制（模板方法模式）
- 子类只需实现perform()方法

**具体命令实现（AppendCommand、InsertCommand、DeleteCommand、ReplaceCommand）**
- 封装具体的文本编辑操作
- 自动支持undo/redo功能

**CommandHistory（命令历史管理器）**
- 管理undo/redo历史栈
- **特色设计**：每个WorkspaceFile拥有独立的CommandHistory实例
- 确保不同文件的undo/redo操作完全独立，互不影响

#### 1.2.5 事件模块

**EventBus / SimpleEventBus（事件总线）**
- 作为事件发布/订阅的中心
- 实现模块间解耦
- 使用Map<EventType, List<Observer>>管理订阅关系

**Event / EventType（事件对象/事件类型）**
- Event封装事件信息（类型、时间戳、载荷）
- EventType枚举定义事件类型（COMMAND_EXECUTED、SESSION_STARTED、SESSION_ENDED）

**Observer（观察者接口）**
- 定义观察者更新方法

#### 1.2.6 日志模块

**LoggingService（日志服务）**
- 实现Observer接口，订阅COMMAND_EXECUTED事件
- 记录命令执行日志到`.filename.log`文件
- 支持启用/禁用日志、读取日志内容
- **特色设计**：通过Observer模式实现与命令处理器的解耦

### 1.3 模块依赖关系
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

具体图示见下：
![alt text](image-1.png)

**依赖关系说明：**
- CommandProcessor依赖于Workspace、EventBus、LoggingService、WorkspaceCaretaker
- WorkspaceImpl作为核心模块，依赖EventBus、LoggingService、Editor等
- WorkspaceFile封装Editor和CommandHistory，实现文件级别的状态管理
- LoggingService通过Observer模式订阅EventBus的事件，实现解耦
- NormalizedEditorDecorator通过装饰器模式扩展Editor功能

### 1.4 项目仓库结构

项目采用标准的Maven项目结构，源代码和测试代码分层组织，符合Java项目的规范实践。

```
Soft_Design_lab/
├── demo/                                    # Maven 项目模块
│   ├── pom.xml                              # Maven 配置文件
│   ├── src/
│   │   ├── main/                            # 源代码目录
│   │   │   ├── java/                        # Java 源代码
│   │   │   │   └── com/
│   │   │   │       └── texteditor/
│   │   │   │           ├── Main.java       # 程序入口
│   │   │   │           ├── command/         # 命令模块
│   │   │   │   │       ├── Command.java                    # 命令接口
│   │   │   │   │       ├── CommandHistory.java            # 命令历史管理器
│   │   │   │   │       ├── CommandProcessor.java          # 命令处理器
│   │   │   │   │       ├── AbstractTextCommand.java        # 抽象命令基类
│   │   │   │   │       └── commands/                       # 具体命令实现
│   │   │   │   │           ├── AppendCommand.java         # 追加命令
│   │   │   │   │           ├── InsertCommand.java         # 插入命令
│   │   │   │   │           ├── DeleteCommand.java         # 删除命令
│   │   │   │   │           └── ReplaceCommand.java        # 替换命令
│   │   │   │   │       ├── editor/         # 编辑器模块
│   │   │   │   │       ├── Editor.java                     # 编辑器接口
│   │   │   │   │       ├── TextEditor.java                 # 文本编辑器实现
│   │   │   │   │       ├── EditorDecorator.java            # 装饰器基类
│   │   │   │   │       └── NormalizedEditorDecorator.java  # 换行符规范化装饰器
│   │   │   │   │       ├── workspace/     # 工作区模块
│   │   │   │   │       ├── Workspace.java                  # 工作区接口
│   │   │   │   │       ├── WorkspaceImpl.java              # 工作区实现（Originator）
│   │   │   │   │       ├── WorkspaceFile.java              # 工作区文件封装
│   │   │   │   │       ├── WorkspaceMemento.java           # 备忘录
│   │   │   │   │       ├── WorkspaceCaretaker.java         # 备忘录管理者（Caretaker）
│   │   │   │   │       └── WorkspaceState.java              # 工作区状态序列化
│   │   │   │   │       ├── event/          # 事件模块
│   │   │   │   │       ├── Event.java                       # 事件对象
│   │   │   │   │       ├── EventBus.java                    # 事件总线接口
│   │   │   │   │       ├── SimpleEventBus.java             # 事件总线实现
│   │   │   │   │       ├── EventType.java                   # 事件类型枚举
│   │   │   │   │       └── Observer.java                    # 观察者接口
│   │   │   │           └── logging/        # 日志模块
│   │   │   │               └── LoggingService.java         # 日志服务（Observer）
│   │   │   └── resources/                  # 资源文件目录（当前为空）
│   │   └── test/                           # 测试代码目录
│   │       └── java/                       # Java 测试代码
│   │           └── com/
│   │               └── texteditor/
│   │                   ├── command/
│   │                   │   └── CommandHistoryTest.java     # 命令历史测试
│   │                   ├── editor/
│   │                   │   └── TextEditorTest.java         # 编辑器测试
│   │                   ├── workspace/
│   │                   │   └── WorkspaceImplTest.java     # 工作区测试
│   │                   ├── logging/
│   │                   │   └── LoggingServiceTest.java     # 日志服务测试
│   │                   └── support/
│   │                       └── ConsoleLoggingExtension.java # JUnit扩展（测试输出增强）
│   └── target/                             # Maven 构建输出目录（编译后的class文件、jar包等）
├── ARCHITECTURE.md                         # 架构设计文档（本文档）
├── README.md                               # 项目运行说明文档
├── TESTING.md                              # 自动化测试文档
├── TEST_STEPS.md                           # 手动完整测试步骤文档
├── LabStructure.md                         # 软件架构设计文档（初稿修改版）
└── .gitignore                              # Git 忽略文件配置
```

**目录结构说明：**

1. **demo/** - Maven项目根目录
   - `pom.xml` - Maven配置文件，定义项目依赖和构建配置

2. **src/main/java/** - 源代码目录
   - 按照包结构组织：`com.texteditor.*`
   - **command/** - 命令模块：命令接口、命令历史、命令处理器、具体命令实现
   - **editor/** - 编辑器模块：编辑器接口、实现、装饰器
   - **workspace/** - 工作区模块：工作区接口、实现、文件封装、备忘录相关类
   - **event/** - 事件模块：事件总线、事件对象、观察者接口
   - **logging/** - 日志模块：日志服务实现

3. **src/test/java/** - 测试代码目录
   - 测试代码结构与源代码结构对应
   - 每个模块都有对应的测试类
   - **support/** - 测试支持工具：ConsoleLoggingExtension用于增强测试输出

4. **target/** - Maven构建输出目录
   - 包含编译后的class文件、打包的jar文件、测试报告等
   - 此目录通常被`.gitignore`忽略，不纳入版本控制

**文件组织原则：**
- **按模块划分**：每个功能模块有独立的包目录
- **接口与实现分离**：接口和实现类在同一包下，便于管理
- **测试代码对应**：测试代码结构与源代码结构保持一致
- **符合Maven标准**：遵循Maven标准目录结构（src/main/java、src/test/java）

## 2. 核心设计

### 2.1 设计模式应用说明

#### 2.1.1 Memento（备忘录模式）

**应用场景：** 工作区状态的持久化和恢复

**角色划分：**
- **Originator（发起人）**：`WorkspaceImpl`
- **Memento（备忘录）**：`WorkspaceMemento`
- **Caretaker（管理者）**：`WorkspaceCaretaker`

**设计图：**
![alt text](image-2.png)

**设计要点：**
1. **职责清晰**：WorkspaceMemento只保存状态数据，WorkspaceImpl负责创建和恢复，WorkspaceCaretaker负责管理
2. **封装性好**：WorkspaceImpl的内部状态被安全地保存和恢复，外部不需要知道内部实现
3. **可维护性强**：如果需要修改状态序列化方式，只需修改WorkspaceImpl的serializeState()和deserializeState()
4. **扩展性好**：可以轻松添加新的状态类型，而无需修改核心逻辑

**持久化流程：**
1. 程序退出时，WorkspaceImpl.saveState()创建WorkspaceMemento
2. WorkspaceCaretaker保存备忘录
3. 将序列化状态写入`.editor_workspace`文件
4. 程序启动时，从文件读取状态，通过WorkspaceCaretaker获取备忘录
5. WorkspaceImpl.loadState()恢复状态

#### 2.1.2 Command（命令模式）

**应用场景：** 实现undo/redo功能

**角色划分：**
- **Command（命令接口）**：`Command`
- **ConcreteCommand（具体命令）**：`AppendCommand`、`InsertCommand`、`DeleteCommand`、`ReplaceCommand`
- **Invoker（调用者）**：`CommandProcessor`
- **Receiver（接收者）**：`Editor`
- **CommandHistory（命令历史）**：`CommandHistory`

**设计图：**
![alt text](image-3.png)

**设计要点：**
1. **模板方法模式**：AbstractTextCommand在execute()中保存快照，undo()中恢复快照，子类只需实现perform()
2. **独立命令历史**：每个WorkspaceFile拥有独立的CommandHistory实例，确保不同文件的undo/redo互不影响
3. **命令封装**：每个命令包含执行所需的所有信息，支持延迟执行和撤销

**执行流程：**
1. CommandProcessor创建命令对象（如AppendCommand）
2. 调用executeTextCommand()执行命令
3. 命令执行前保存快照（AbstractTextCommand.execute()）
4. 执行具体操作（子类perform()方法）
5. 将命令记录到文件的CommandHistory
6. 发布COMMAND_EXECUTED事件

**撤销流程：**
1. 用户输入undo命令
2. CommandProcessor从活动文件的CommandHistory获取undo栈
3. 弹出命令并调用undo()
4. 恢复执行前的快照
5. 将命令放入redo栈

#### 2.1.3 Observer（观察者模式）

**应用场景：** 事件通知机制和日志记录

**角色划分：**
- **Subject（主题）**：`EventBus`
- **Observer（观察者）**：`LoggingService`（实现Observer接口）
- **ConcreteSubject（具体主题）**：`SimpleEventBus`
- **Event（事件）**：`Event`

**设计图：**
![alt text](image-4.png)

**设计要点：**
1. **解耦设计**：CommandProcessor不需要直接依赖LoggingService，通过EventBus发布事件
2. **可扩展性**：可以轻松添加新的观察者（如统计模块、通知模块）
3. **事件驱动**：基于事件驱动的架构，模块间通信更加灵活

**工作流程：**
1. CommandProcessor执行命令后，创建Event对象
2. 通过EventBus.publish()发布COMMAND_EXECUTED事件
3. SimpleEventBus查找订阅该事件类型的观察者
4. 调用LoggingService.update()方法
5. LoggingService检查文件是否启用日志，如果是则写入日志文件

#### 2.1.4 Decorator（装饰器模式）

**应用场景：** 扩展编辑器功能（换行符规范化）

**角色划分：**
- **Component（组件）**：`Editor`
- **ConcreteComponent（具体组件）**：`TextEditor`
- **Decorator（装饰器）**：`EditorDecorator`
- **ConcreteDecorator（具体装饰器）**：`NormalizedEditorDecorator`

**设计图：**
![alt text](image-5.png)

**设计要点：**
1. **动态扩展**：可以在运行时动态地为Editor添加功能，而不修改原有代码
2. **组合优于继承**：通过组合的方式扩展功能，避免类爆炸
3. **开闭原则**：对扩展开放，对修改关闭

**使用场景：**
- 当前：NormalizedEditorDecorator统一换行符处理
- 未来：可以添加XMLValidatorDecorator、SyntaxHighlightDecorator等

### 2.2 其他设计相关说明

#### 2.2.1 项目几个关键点设计

**1. 每个Editor拥有独立的undo/redo状态**

**设计背景：** 在多文件编辑场景下，不同文件的undo/redo操作应该互不影响。

**实现方式：**
- 每个WorkspaceFile在构造时创建独立的CommandHistory实例
- CommandProcessor从活动文件的CommandHistory获取undo/redo栈
- 确保不同文件的命令历史完全隔离

**优势：**
- 符合用户直觉：对test1.txt的undo不会影响test2.txt
- 提高可用性：用户可以独立管理每个文件的编辑历史
- 降低耦合：文件之间的状态互不干扰

**2. 最近使用文件切换机制**

**设计背景：** 关闭活动文件后，需要智能地切换到其他文件。

**实现方式：**
- WorkspaceImpl维护recentFiles列表（List<Path>）
- loadFile()、initFile()、switchActiveFile()时更新recentFiles
- closeFile()时，如果关闭的是活动文件，切换到recentFiles的最后一个文件

**优势：**
- 提升用户体验：关闭文件后自动切换到最近使用的文件
- 符合常见编辑器的行为模式

**3. 支持保存到新路径**

**设计背景：** init创建的新缓冲区，save时应该支持保存到指定路径（包括新路径）。

**实现方式：**
- saveFile()方法支持两种模式：
  - 如果指定路径在已打开文件列表中，保存到该路径
  - 如果指定路径不在列表中，将当前活动文件保存到新路径，并更新文件路径

**优势：**
- 灵活性：支持"另存为"功能
- 兼容性：保持与原有save命令的兼容

**4. 空字符串替换等同于删除**

**设计背景：** replace命令支持空字符串作为替换文本，效果等同于删除。

**实现方式：**
- tokenize()方法正确解析空字符串""（引号内的空内容）
- replace命令将空字符串传递给Editor.replace()方法

**优势：**
- 功能完整性：replace命令可以完全替代delete命令
- 用户友好：提供更灵活的操作方式

**5. 详细的错误提示**

**设计背景：** 用户操作错误时，应该提供清晰的错误信息。

**实现方式：**
- delete命令区分"行号越界"和"列号越界"错误


**优势：**
- 提高可调试性：用户可以快速定位问题
- 改善用户体验：减少困惑

#### 2.2.2 架构设计原则

**1. 单一职责原则（SRP）**
- 每个模块只负责一个明确的功能
- CommandProcessor负责命令解析和分发
- Workspace负责文件管理
- Editor负责文本操作
- LoggingService负责日志记录

**2. 开闭原则（OCP）**
- 通过装饰器模式扩展Editor功能，无需修改原有代码
- 通过Observer模式添加新的观察者，无需修改EventBus

**3. 依赖倒置原则（DIP）**
- 高层模块依赖抽象（接口），不依赖具体实现
- CommandProcessor依赖Workspace接口，不依赖WorkspaceImpl
- 通过EventBus实现模块间解耦

**4. 接口隔离原则（ISP）**
- 接口设计精简，只包含必要的方法
- Command接口只包含命令执行相关的方法

**5. 组合优于继承**
- 使用组合方式实现功能扩展（装饰器模式）
- WorkspaceFile组合Editor和CommandHistory

#### 2.2.3 数据流设计

**命令执行流程：**
![alt text](image-6.png)

**状态持久化流程：**
![alt text](image-7.png)

## 3. 运行说明

### 3.1 使用的编程语言及版本

- **编程语言**：Java
- **版本**：Java 17（`maven.compiler.release=17`）
- **构建工具**：vscode + maven插件
- **测试框架**：JUnit 5.10.1
- **操作系统**：Windows 11

### 3.2 安装依赖的步骤

1. **安装 JDK 17**
   - 下载并安装 JDK 17
   - 将 `java`、`javac` 加入系统 `PATH` 环境变量
   - 验证安装：`java -version` 应显示版本 17

2. **安装 Apache Maven**
   - 下载并安装 Maven 3.8 或更高版本
   - 将 `mvn` 加入系统 `PATH` 环境变量
   - 验证安装：`mvn -version` 应显示 Maven 版本信息

3. **首次构建项目**
   ```bash
   cd demo
   mvn clean package
   ```
   Maven 会自动解析 `pom.xml`、下载依赖（JUnit 5）并产出 `target/cli-editor-1.0-SNAPSHOT.jar`

### 3.3 运行程序的命令

#### 方式一：使用 Maven 直接运行（推荐）

```bash
cd demo
mvn compile exec:java
```

或者直接运行（会自动编译）：
```bash
cd demo
mvn exec:java
```

#### 方式二：先打包再运行

```bash
cd demo
# 打包（首次运行或代码修改后需要）
mvn clean package

# 运行
java -cp target\cli-editor-1.0-SNAPSHOT.jar com.texteditor.Main
```

**Windows 系统：**
```bash
java -cp target\cli-editor-1.0-SNAPSHOT.jar com.texteditor.Main
```

**Linux/macOS 系统：**
```bash
java -cp target/cli-editor-1.0-SNAPSHOT.jar com.texteditor.Main
```

#### 启动成功标志

看到以下提示表示启动成功：
```
命令行文本编辑器已启动，输入命令开始操作 (exit 退出)
>
```

此时可以输入命令，例如：
```
> init test.txt
> append "Hello World"
> show
> editor-list
> exit
```

### 3.4 运行测试的命令

```bash
cd demo
mvn test
```

**测试框架：** JUnit 5 + 自定义 `ConsoleLoggingExtension`

**测试输出：** 每条测试都会在控制台打印：
```
[TEST] START | command append: add line at file tail
[TEST] END   | command append: add line at file tail -> PASS (0 ms)
```

**测试统计：** 共 28 个自动化测试用例，覆盖所有 18 个命令的核心功能。

所有 Editor、CommandHistory、Workspace、Logging 层的测试均通过时，Maven 输出 `BUILD SUCCESS`。

## 4. 测试文档

### 4.1 测试用例列表

| 编号 | 范畴 | 测试内容 | 预期结果 | 覆盖方式 |
| --- | --- | --- | --- | --- |
| TC-ED-01 | 编辑器 | `append/insert/delete/replace/show` 行为与异常提示 | 文本按指定位置修改；越界时抛出 `IllegalArgumentException` | `TextEditorTest`（配合 `ConsoleLoggingExtension` 输出命令说明） |
| TC-ED-02 | 编辑器装饰器 | `NormalizedEditorDecorator` 统一换行符 | `\r\n`、`\r` 均转换为 `\n` | `TextEditorTest#normalizedDecoratorUnifiesLineSeparators` |
| TC-ED-03 | 编辑器 | `replace` 命令支持空字符串替换 | 空字符串替换等同于删除 | `TextEditorTest#replaceWithEmptyStringEqualsDelete` |
| TC-ED-04 | 编辑器 | `delete` 命令错误提示 | 行号或列号越界时提示相应的范围错误 | `TextEditorTest#deleteLineOutOfBoundsThrows`, `deleteColumnOutOfBoundsThrows` |
| TC-CM-01 | 命令历史 | 记录可撤销命令，支持 undo/redo | `CommandHistory.undo/redo` 返回 true，重复执行仅对可撤销命令生效 | `CommandHistoryTest` |
| TC-WS-01 | 工作区加载 | `loadFile` 打开既有文件并设置为活动文件 | `WorkspaceImpl#getOpenFiles` 包含目标文件，`getActiveEditor` 可读写 | `WorkspaceImplTest#loadFileTracksActivityAndModification` |
| TC-WS-02 | 工作区持久化 | `saveState/loadState` 恢复文件列表、活动文件、日志标记 | 重新构建 `WorkspaceImpl` 后仍保留原有文件与日志状态 | `WorkspaceImplTest#saveStateAndLoadStateRestoreFilesAndFlags` |
| TC-WS-03 | 工作区初始化 | `initFile` 创建新缓冲区，支持 `with-log` 选项 | 新缓冲区标记为已修改，`with-log` 时首行添加 `# log` | `WorkspaceImplTest#initFileCreatesNewBuffer`, `initFileWithLogCreatesBufferWithLogHeader` |
| TC-WS-04 | 工作区初始化 | `initFile` 在文件已存在时抛出异常 | 抛出 `IOException` 提示文件已存在 | `WorkspaceImplTest#initFileThrowsWhenFileExists` |
| TC-WS-05 | 工作区保存 | `saveFile` 保存文件并清除修改标记 | 文件写入磁盘，`isModified()` 返回 false | `WorkspaceImplTest#saveFileClearsModifiedFlag` |
| TC-WS-06 | 工作区保存 | `saveAllFiles` 保存所有打开的文件 | 所有文件的修改标记被清除 | `WorkspaceImplTest#saveAllFilesSavesAllOpenFiles` |
| TC-WS-07 | 工作区切换 | `switchActiveFile` 切换活动文件并更新最近使用列表 | 活动文件正确切换，最近使用列表更新 | `WorkspaceImplTest#switchActiveFileUpdatesRecentFiles` |
| TC-WS-08 | 工作区关闭 | `closeFile` 关闭活动文件后切换到最近使用的文件 | 关闭后切换到最近通过 `load` 或 `edit` 切换到的文件 | `WorkspaceImplTest#closeFileSwitchesToRecentlyUsedFile`, `closeFileSwitchesToMostRecentlyUsedViaLoadOrEdit` |
| TC-WS-09 | 工作区关闭 | `closeFile` 关闭非活动文件时不切换活动文件 | 活动文件保持不变 | `WorkspaceImplTest#closeNonActiveFileDoesNotSwitch` |
| TC-WS-10 | 工作区关闭 | `closeFile` 关闭最后一个文件时活动文件为 null | `getActiveFile()` 返回 `Optional.empty()` | `WorkspaceImplTest#closeLastFileMakesActiveFileNull` |
| TC-WS-11 | 日志管理 | `disableLogging` 禁用文件日志 | 文件的日志开关状态变为 false | `WorkspaceImplTest#disableLoggingTurnsOffLogging` |
| TC-WS-12 | 独立undo/redo | 每个Editor拥有独立的undo/redo状态 | 不同文件的undo/redo操作互不影响 | `WorkspaceImplTest#eachEditorHasIndependentUndoRedoState` |
| TC-LOG-01 | 日志监听 | 启用日志的文件在命令执行时写入 `.filename.log` | 日志包含 `command args` 字样与时间戳 | `LoggingServiceTest#writesLogEntryWhenCommandExecuted` |
| TC-CLI-01 | 命令行流（手动） | 18个命令完整功能测试 | 所有命令正常工作，符合实验要求 | 手动场景脚本（见下方详细测试步骤） |

### 4.2 测试执行结果

#### 4.2.1 自动化测试结果

**执行命令：**
```bash
cd demo
mvn test
```

**测试统计：**
- **总测试数：** 28 (2 + 11 + 1 + 14)
- **通过：** 28
- **失败：** 0
- **错误：** 0
- **跳过：** 0

**各测试类执行情况：**

| 测试类 | 测试数 | 通过 | 失败 | 错误 | 耗时 |
| --- | --- | --- | --- | --- | --- |
| `CommandHistoryTest` | 2 | 2 | 0 | 0 | ~0.011s |
| `TextEditorTest` | 11 | 11 | 0 | 0 | ~0.023s |
| `LoggingServiceTest` | 1 | 1 | 0 | 0 | ~0.023s |
| `WorkspaceImplTest` | 14 | 14 | 0 | 0 | ~0.054s |

**测试输出示例：**
```
[TEST] START  | command append: add line at file tail
[TEST] END    | command append: add line at file tail -> PASS (0 ms)
[TEST] START  | command undo/redo: revert and reapply last text command
[TEST] END    | command undo/redo: revert and reapply last text command -> PASS (1 ms)
[TEST] START  | command close: switch to most recently used file via load/edit
[TEST] END    | command close: switch to most recently used file via load/edit -> PASS (8 ms)
[TEST] START  | command init: create new buffer with optional log
[TEST] END    | command init: create new buffer with optional log -> PASS (2 ms)
[TEST] START  | commands saveState/loadState: restore files, active file, logging flag
[TEST] END    | commands saveState/loadState: restore files, active file, logging flag -> PASS (12 ms)
```

**最终结果：**
```
[INFO] Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

#### 4.2.2 手工回归测试结果
详细手动测试步骤写入了`demo\TEST_STEPS.md`文件，请参考。


> **最近一次测试执行时间：** 2025-11-24 
> **测试环境：** Java 17, Maven 3.x, Windows 11 
> **测试覆盖：** 28个自动化测试用例，覆盖所有18个命令的核心功能，包括每个Editor独立undo/redo状态的验证

