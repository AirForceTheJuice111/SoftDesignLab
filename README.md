# SoftDesignLab

## 运行说明

- **编程语言与版本**：Java 17（`maven.compiler.release=17`）

### 安装依赖
1. 安装 JDK 17，并将 `java`、`javac` 加入 `PATH`
2. 安装 Apache Maven（3.8+）
3. 在仓库根目录执行：
   ```bash
   cd demo
   mvn clean package
   ```
   Maven 会自动解析 `pom.xml`、下载依赖并产出 `target/cli-editor-1.0-SNAPSHOT.jar`

### 运行程序
1. 切换到模块目录：`cd demo`
2. 启动命令行文本编辑器：
   ```bash
   java -cp target\cli-editor-1.0-SNAPSHOT.jar com.texteditor.Main
   ```
   出现 `>` 提示后即可输入 `init/load/append/editor-list/exit` 等命令。

### 运行自动化测试
```bash
cd demo
mvn test
```
测试框架：JUnit 5 + 自定义 `ConsoleLoggingExtension`。每条测试都会在控制台打印
`[TEST] START | ...` 和 `[TEST] END | ... -> PASS/FAIL`，可直观看到当前验证的命令、
耗时与结果。所有 Editor、CommandHistory、Workspace、Logging 层的测试均通过时，
Maven 输出 `BUILD SUCCESS`。

