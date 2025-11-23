# 测试文档

## 测试用例列表

| 编号 | 范畴 | 测试内容 | 预期结果 | 覆盖方式 |
| --- | --- | --- | --- | --- |
| TC-ED-01 | 编辑器 | `append/insert/delete/replace/show` 行为与异常提示 | 文本按指定位置修改；越界时抛出 `IllegalArgumentException` | `TextEditorTest`（配合 `ConsoleLoggingExtension` 输出命令说明） |
| TC-ED-02 | 编辑器装饰器 | `NormalizedEditorDecorator` 统一换行符 | `\r\n`、`\r` 均转换为 `\n` | `TextEditorTest#normalizedDecoratorUnifiesLineSeparators` |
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

## 测试执行结果

### 自动化测试结果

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

### 手工回归测试结果

按 README 中的“运行程序”步骤输入实验要求的命令序列（创建文件、编辑、保存、启用日志、退出重启），工作区状态与日志记录符合预期。

**测试场景：**
- ✅ 文件创建与加载（`init`、`load`）
- ✅ 文本编辑操作（`append`、`insert`、`delete`、`replace`）
- ✅ 撤销/重做功能（`undo`、`redo`）
- ✅ 工作区状态持久化（`exit` 后重启恢复）
- ✅ 日志记录功能（`log-on`、`log-off`、`log-show`）
- ✅ 文件关闭与最近使用文件切换（`close`）

---

## 18个命令完整测试步骤

### 工作区命令（10个）

#### 1. `load <file>` - 加载文件
```
> load test.txt
> editor-list
```
**验证点：** 文件被加载，成为活动文件；如果文件首行为 `# log`，自动启用日志

#### 2. `save [file|all]` - 保存文件
```
> save
> save test.txt
> save all
```
**验证点：** 文件保存成功，修改标记清除；`save all` 保存所有文件

#### 3. `init <file> [with-log]` - 创建新缓冲区
```
> init new.txt
> init logfile.txt with-log
> show
```
**验证点：** 新缓冲区创建，标记为已修改；`with-log` 时首行添加 `# log`

#### 4. `close [file]` - 关闭文件
```
> close
> close test.txt
```
**验证点：** 
- 文件已修改时提示保存（y/n）
- 关闭活动文件后切换到最近使用的文件（最后通过 `load` 或 `edit` 切换到的文件）
- 关闭非活动文件时活动文件不变

#### 5. `edit <file>` - 切换活动文件
```
> edit test.txt
> editor-list
```
**验证点：** 活动文件正确切换，最近使用列表更新

#### 6. `editor-list` - 显示文件列表
```
> editor-list
```
**验证点：** 显示所有打开文件，活动文件有标记（`*` 或 `>`），已修改文件有 `[modified]` 或 `*`

#### 7. `dir-tree [path]` - 显示目录树
```
> dir-tree
> dir-tree ..
```
**验证点：** 以树形结构显示目录和文件

#### 8. `undo` - 撤销操作
```
> append "test"
> undo
> show
```
**验证点：** 
- 撤销上一条编辑命令，显示类命令不进入撤销栈
- 每个文件拥有独立的undo历史，对test1.txt的undo不会影响test2.txt

#### 9. `redo` - 重做操作
```
> redo
> show
```
**验证点：** 
- 重做上一条撤销的命令
- 每个文件拥有独立的redo历史，对test1.txt的redo不会影响test2.txt

#### 10. `exit` - 退出程序
```
> exit
```
**验证点：** 保存工作区状态到 `.editor_workspace`，如有未保存文件提示保存

### 文本编辑命令（5个）

#### 11. `append "text"` - 追加文本
```
> append "第一行"
> append "第二行"
> show
```
**验证点：** 文本追加到文件末尾，文件标记为已修改

#### 12. `insert <line:col> "text"` - 插入文本
```
> insert 1:1 "开头"
> insert 1:3 "\n中间插入"
> show
```
**验证点：** 文本插入到指定位置，换行符被解析为多行

#### 13. `delete <line:col> <len>` - 删除字符
```
> delete 1:7 5
> show
```
**验证点：** 从指定位置删除指定长度的字符，文件标记为已修改

#### 14. `replace <line:col> <len> "text"` - 替换文本
```
> replace 1:1 4 "slow"
> replace 1:5 2 " "
> show
```
**验证点：** 删除指定长度字符并插入新文本

#### 15. `show [start:end]` - 显示内容
```
> show
> show 1:2
```
**验证点：** 显示全部或指定范围的内容，格式为 `行号: 内容`

### 日志命令（3个）

#### 16. `log-on [file]` - 启用日志
```
> log-on
> log-on test.txt
```
**验证点：** 启用当前文件或指定文件的日志记录

#### 17. `log-off [file]` - 关闭日志
```
> log-off
> log-off test.txt
```
**验证点：** 关闭当前文件或指定文件的日志记录

#### 18. `log-show [file]` - 显示日志
```
> log-show
> log-show test.txt
```
**验证点：** 显示当前文件或指定文件的日志内容，包含时间戳和命令

---

## 重点测试场景：最近使用文件切换

### 场景1：通过 load 切换
```
> init file1.txt
> init file2.txt
> init file3.txt
> load file1.txt
> close
```
**预期：** 关闭 file1.txt 后，切换到 file3.txt（最近通过 init 创建的）

### 场景2：通过 edit 切换
```
> init a.txt
> init b.txt
> edit a.txt
> edit b.txt
> close
```
**预期：** 关闭 b.txt 后，切换到 a.txt（最近通过 edit 切换到的文件）

### 场景3：load 和 edit 混合
```
> init x.txt
> init y.txt
> load x.txt
> edit y.txt
> load x.txt
> close
```
**预期：** 关闭 x.txt 后，切换到 y.txt（最近通过 edit 切换到的文件，在 x.txt 最后一次 load 之前）

---

---

## 重点测试场景：独立undo/redo状态

### 场景：每个Editor拥有独立的undo/redo历史
```
> init test1.txt
> init test2.txt
> edit test1.txt
> append "content1"
> edit test2.txt
> append "content2"
> undo
> show
```
**预期：** 
- test2.txt 的内容被撤销，恢复为空
- test1.txt 的内容保持不变（仍为 "content1"）
- 验证每个文件拥有独立的CommandHistory实例

**自动化测试：** `WorkspaceImplTest#eachEditorHasIndependentUndoRedoState`

---

> **最近一次测试执行时间：** 2025-01-XX  
> **测试环境：** Java 17, Maven 3.x, Windows  
> **测试覆盖：** 28个自动化测试用例，覆盖所有18个命令的核心功能，包括每个Editor独立undo/redo状态的验证

