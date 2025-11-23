# SoftDesignLab - 命令行文本编辑器

## 项目简介

基于命令行的文本编辑器，支持多文件编辑、工作区管理、日志记录、状态持久化等功能。  
实现了多种设计模式：**Memento（备忘录）**、**Observer（观察者）**、**Command（命令）**、**Decorator（装饰器）**。

## 运行说明

### 环境要求

- **编程语言与版本**：Java 17（`maven.compiler.release=17`）
- **构建工具**：Apache Maven 3.8+
- **操作系统**：Windows / Linux / macOS

### 安装依赖

1. 安装 JDK 17，并将 `java`、`javac` 加入 `PATH`
2. 安装 Apache Maven（3.8+）
3. 首次运行前，在项目根目录执行：
   ```bash
   cd demo
   mvn clean package
   ```
   Maven 会自动解析 `pom.xml`、下载依赖并产出 `target/cli-editor-1.0-SNAPSHOT.jar`

### 运行程序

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

### 支持的命令（共18个）

#### 工作区命令（10个）
- `load <file>` - 加载文件
- `save [file|all]` - 保存文件
- `init <file> [with-log]` - 创建新缓冲区
- `close [file]` - 关闭文件
- `edit <file>` - 切换活动文件
- `editor-list` - 显示文件列表
- `dir-tree [path]` - 显示目录树
- `undo` - 撤销操作
- `redo` - 重做操作
- `exit` - 退出程序

#### 文本编辑命令（5个）
- `append "text"` - 追加文本
- `insert <line:col> "text"` - 插入文本
- `delete <line:col> <len>` - 删除字符
- `replace <line:col> <len> "text"` - 替换文本
- `show [start:end]` - 显示内容

#### 日志命令（3个）
- `log-on [file]` - 启用日志
- `log-off [file]` - 关闭日志
- `log-show [file]` - 显示日志

详细命令说明和测试步骤请参考 `TEST_STEPS.md`。

### 运行自动化测试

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

详细测试用例和结果请参考 `TESTING.md`。

## 项目结构

```
Soft_Design_lab/
├── demo/                          # Maven 项目模块
│   ├── src/
│   │   ├── main/java/             # 源代码
│   │   └── test/java/             # 测试代码
│   └── pom.xml                    # Maven 配置文件
├── README.md                       # 项目运行说明文档
├── TESTING.md                     # 测试文档
├── TEST_STEPS.md                  # 完整测试步骤
└── LabStructure.md                # 软件架构设计文档
```

## 设计模式应用

- **Memento（备忘录模式）**：工作区状态持久化和恢复
- **Observer（观察者模式）**：事件通知机制和日志记录
- **Command（命令模式）**：实现 undo/redo 功能
- **Decorator（装饰器模式）**：扩展编辑器功能（如换行符规范化）

详细设计说明请参考 `LabStructure.md`。

## 注意事项

1. **工作区状态持久化**：程序退出时会在当前目录创建 `.editor_workspace` 文件保存工作区状态，下次启动时自动恢复。
2. **日志文件**：启用日志的文件会在同目录生成 `.filename.log` 文件。
3. **独立 undo/redo**：每个文件拥有独立的 undo/redo 历史，互不影响。
4. **最近使用文件**：关闭文件后会自动切换到最近通过 `load` 或 `edit` 切换到的文件。

