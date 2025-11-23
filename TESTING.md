# 测试文档

## 测试用例列表

| 编号 | 范畴 | 测试内容 | 预期结果 | 覆盖方式 |
| --- | --- | --- | --- | --- |
| TC-ED-01 | 编辑器 | `append/insert/delete/replace/show` 行为与异常提示 | 文本按指定位置修改；越界时抛出 `IllegalArgumentException` | `TextEditorTest`（配合 `ConsoleLoggingExtension` 输出命令说明） |
| TC-ED-02 | 编辑器装饰器 | `NormalizedEditorDecorator` 统一换行符 | `\r\n`、`\r` 均转换为 `\n` | `TextEditorTest#normalizedDecoratorUnifiesLineSeparators` |
| TC-CM-01 | 命令历史 | 记录可撤销命令，支持 undo/redo | `CommandHistory.undo/redo` 返回 true，重复执行仅对可撤销命令生效 | `CommandHistoryTest` |
| TC-WS-01 | 工作区加载 | `loadFile` 打开既有文件并设置为活动文件 | `WorkspaceImpl#getOpenFiles` 包含目标文件，`getActiveEditor` 可读写 | `WorkspaceImplTest#loadFileTracksActivityAndModification` |
| TC-WS-02 | 工作区持久化 | `saveState/loadState` 恢复文件列表、活动文件、日志标记 | 重新构建 `WorkspaceImpl` 后仍保留原有文件与日志状态 | `WorkspaceImplTest#saveStateAndLoadStateRestoreFilesAndFlags` |
| TC-LOG-01 | 日志监听 | 启用日志的文件在命令执行时写入 `.filename.log` | 日志包含 `command args` 字样与时间戳 | `LoggingServiceTest#writesLogEntryWhenCommandExecuted` |
| TC-CLI-01 | 命令行流（手动） | `init/load/save/editor-list/undo/redo/log-on/off` 正常协作 | 终端输出与文件状态符合实验描述 | 手动场景脚本（README “运行说明”后操作） |

## 测试执行结果

- 自动化测试：在 `demo` 目录执行 `mvn test`，所有单元测试通过，`ConsoleLoggingExtension` 会打印类似 `[TEST] START | command append ...` 的英文提示，Maven 最终输出 `BUILD SUCCESS`。
- 手工回归：按 README 中的“运行程序”步骤输入实验要求的命令序列（创建文件、编辑、保存、启用日志、退出重启），工作区状态与日志记录符合预期。

> 最近一次测试日期：`mvn test` 由 `cmd /c "cd /d D:\Soft_Design_lab\demo && mvn -q test"` 触发，完成于当前提交前。

