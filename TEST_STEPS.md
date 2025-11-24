# 完整测试步骤 - 所有18个命令

## 准备工作
1. 进入项目目录：`cd demo`
2. 编译项目：`mvn compile`
3. 运行程序：`mvn exec:java -Dexec.mainClass="com.texteditor.Main"`

---

## 第一阶段：基础文件操作（命令 1-3）

### 步骤1：创建新缓冲区（init）
```
> init test1.txt
> show
> editor-list
```
**预期结果：**
- 创建空缓冲区，标记为已修改
- `editor-list` 显示 test1.txt，有 `[modified]` 标记

### 步骤2：创建带日志的缓冲区（init with-log）
```
> init test2.txt with-log
> show
```
**预期结果：**
- 创建缓冲区，首行为 `# log`
- 自动启用日志

### 步骤3：加载已存在文件（load）
```
> load test1.txt
> editor-list
```
**预期结果：**
- test1.txt 成为活动文件
- `editor-list` 显示活动文件标记（`*` 或 `>`）

---

## 第二阶段：文本编辑操作（命令 11-15）

### 步骤4：追加文本（append）
```
> append "第一行内容"
> append "第二行内容"
> show
```
**预期结果：**
- 文本追加到文件末尾
- 文件标记为已修改

### 步骤5：显示内容（show）
```
> show
> show 1:1
> show 1:2
```
**预期结果：**
- `show` 显示全部内容，格式为 `行号: 内容`
- `show 1:1` 只显示第1行
- `show 1:2` 显示第1-2行

### 步骤6：插入文本（insert）
```
> insert 1:1 "开头插入"
> insert 2:3 "中间插入"
> show
```
**预期结果：**
- 文本插入到指定位置
- 文件标记为已修改

### 步骤7：替换文本（replace）
```
> replace 1:1 4 "替换"
> show
> replace 1:5 2 ""
> show
```
**预期结果：**
- 第一次替换：删除4个字符并插入"替换"
- 第二次替换：空字符串替换等同于删除（删除2个字符）

### 步骤8：删除字符（delete）
```
> append "测试删除"
> delete 1:3 2
> show
```
**预期结果：**
- 从第1行第3列删除2个字符
- 文件标记为已修改

---

## 第三阶段：撤销和重做（命令 8-9）

### 步骤9：撤销操作（undo）
```
> append "撤销测试"
> show
> undo
> show
```
**预期结果：**
- `undo` 后恢复到执行 `append` 之前的状态

### 步骤10：重做操作（redo）
```
> redo
> show
```
**预期结果：**
- `redo` 后恢复到撤销前的状态

### 步骤11：测试独立undo/redo状态
```
> edit test2.txt
> append "文件2内容"
> edit test1.txt
> append "文件1内容"
> show
> undo
> show
> edit test2.txt
> show
```
**预期结果：**
- test1.txt 的 `undo` 只影响 test1.txt
- test2.txt 的内容保持不变（仍为"文件2内容"）
- 验证每个文件拥有独立的undo/redo历史

---

## 第四阶段：多文件管理（命令 4-6）

### 步骤12：切换活动文件（edit）
```
> edit test1.txt
> editor-list
> edit test2.txt
> editor-list
```
**预期结果：**
- 活动文件正确切换
- `editor-list` 显示当前活动文件标记

### 步骤13：显示文件列表（editor-list）
```
> editor-list
```
**预期结果：**
- 显示所有打开的文件
- 活动文件有标记（`*` 或 `>`）
- 已修改文件有 `[modified]` 标记

### 步骤14：显示目录树（dir-tree）
```
> dir-tree
> dir-tree ..
```
**预期结果：**
- 以树形结构显示当前目录
- `dir-tree ..` 显示上级目录

### 步骤15：关闭文件（close）- 测试最近使用文件切换
```
> init file3.txt
> edit test1.txt
> edit test2.txt
> close
```
**预期结果：**
- 关闭 test2.txt 后，自动切换到 test1.txt（最近通过 `edit` 切换到的文件）
- 如果 test2.txt 已修改，会提示保存（输入 `y` 或 `n`）

### 步骤16：关闭文件（close）- 测试保存提示
```
> edit test1.txt
> append "未保存内容"
> close
```
**预期结果：**
- 提示"文件已修改，是否保存? (y/n)"
- 输入 `y`：保存后关闭
- 输入 `n`：直接关闭不保存

---

## 第五阶段：保存操作（命令 2）

### 步骤17：保存当前文件（save）
```
> edit test1.txt
> append "新内容"
> save
> editor-list
```
**预期结果：**
- 文件保存成功
- `editor-list` 中 `[modified]` 标记消失

### 步骤18：保存指定文件（save file）
```
> edit test2.txt
> append "内容"
> save test2.txt
> editor-list
```
**预期结果：**
- test2.txt 保存成功
- 修改标记清除

### 步骤19：保存所有文件（save all）
```
> edit test1.txt
> append "内容1"
> edit test2.txt
> append "内容2"
> save all
> editor-list
```
**预期结果：**
- 所有已修改文件都被保存
- 所有文件的修改标记都被清除

---

## 第六阶段：日志功能（命令 16-18）

### 步骤20：启用日志（log-on）
```
> edit test1.txt
> log-on
> append "测试日志"
> log-show
```
**预期结果：**
- 启用日志后，命令执行会被记录
- `log-show` 显示日志内容，包含时间戳和命令

### 步骤21：显示日志（log-show）
```
> log-show
> log-show test1.txt
```
**预期结果：**
- 显示当前文件或指定文件的日志内容
- 包含命令执行的时间戳

### 步骤22：关闭日志（log-off）
```
> log-off
> append "不记录"
> log-show
```
**预期结果：**
- 关闭日志后，新命令不再记录
- `log-show` 只显示之前的日志

---

## 第七阶段：边界测试和错误处理

### 步骤23：测试delete边界检查
```
> edit test1.txt
> append "测试"
> delete 1:10 5
```
**预期结果：**
- 提示错误："列号越界" 或 "删除长度超出行尾"

### 步骤24：测试replace空字符串
```
> edit test1.txt
> append "测试替换"
> replace 1:3 2 ""
> show
```
**预期结果：**
- 空字符串替换等同于删除
- 从第1行第3列删除2个字符

### 步骤25：测试insert边界检查
```
> edit test1.txt
> insert 10:1 "越界"
```
**预期结果：**
- 提示错误："行号越界" 或 "列号越界"

---

## 第八阶段：工作区状态持久化（命令 10）

### 步骤26：测试exit命令 - 有未保存文件
```
> edit test1.txt
> append "未保存"
> exit
```
**预期结果：**
- 提示"文件已修改，是否保存? (y/n)"
- 输入 `y`：保存后退出
- 输入 `n`：不保存退出
- 工作区状态保存到 `.editor_workspace`

### 步骤27：重新启动程序验证状态恢复
```
> mvn exec:java -Dexec.mainClass="com.texteditor.Main"
> editor-list
```
**预期结果：**
- 之前打开的文件自动恢复
- 活动文件正确恢复
- 日志开关状态正确恢复

---

## 测试检查清单

完成以上步骤后，请确认以下功能：

### ✅ 工作区命令（10个）
- [ ] `load` - 加载文件，自动启用日志（如果首行为 `# log`）
- [ ] `save` - 保存当前文件
- [ ] `save file` - 保存指定文件
- [ ] `save all` - 保存所有文件
- [ ] `init` - 创建新缓冲区
- [ ] `init with-log` - 创建带日志的缓冲区
- [ ] `close` - 关闭文件，提示保存，切换到最近使用的文件
- [ ] `edit` - 切换活动文件
- [ ] `editor-list` - 显示文件列表
- [ ] `dir-tree` - 显示目录树
- [ ] `undo` - 撤销操作（每个文件独立）
- [ ] `redo` - 重做操作（每个文件独立）
- [ ] `exit` - 退出程序，保存状态，提示保存未保存文件

### ✅ 文本编辑命令（5个）
- [ ] `append` - 追加文本
- [ ] `insert` - 插入文本
- [ ] `delete` - 删除字符（边界检查）
- [ ] `replace` - 替换文本（支持空字符串）
- [ ] `show` - 显示内容

### ✅ 日志命令（3个）
- [ ] `log-on` - 启用日志
- [ ] `log-off` - 关闭日志
- [ ] `log-show` - 显示日志

### ✅ 特殊功能验证
- [ ] 每个Editor有独立的undo/redo状态
- [ ] 关闭文件后切换到最近使用的文件（通过 `load` 或 `edit`）
- [ ] 工作区状态持久化（退出后重启恢复）
- [ ] 错误处理（越界检查、空字符串替换等）

---

## 快速测试命令序列（可选）

如果你想快速测试所有命令，可以使用以下命令序列：

```
init test1.txt
init test2.txt with-log
edit test1.txt
append "第一行"
append "第二行"
show
insert 1:1 "开头"
show
replace 1:5 2 "替换"
show
delete 1:3 2
show
undo
show
redo
show
edit test2.txt
append "文件2"
edit test1.txt
undo
show
edit test2.txt
show
editor-list
dir-tree
log-on test1.txt
append "日志测试"
log-show
log-off
save all
close test2.txt
editor-list
exit
```

输入 `y` 保存所有未保存的文件，然后重新启动程序验证状态恢复。




