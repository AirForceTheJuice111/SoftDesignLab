package com.texteditor.editor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class TextEditor implements Editor {
    private List<String> lines = new ArrayList<>();
    private boolean modified;

    public TextEditor() {
    }

    public TextEditor(List<String> initialLines) {
        this.lines = new ArrayList<>(initialLines == null ? List.of() : initialLines);
        this.modified = false;
    }

    @Override
    public void append(String text) {
        Objects.requireNonNull(text, "text");
        lines.add(text);
        modified = true;
    }

    @Override
    public void insert(int line, int column, String text) {
        Objects.requireNonNull(text, "text");
        ensureInsertPosition(line, column);
        int index = line - 1;
        if (lines.isEmpty()) {
            lines.add("");
        }
        String currentLine = lines.get(index);
        if (column - 1 > currentLine.length()) {
            throw new IllegalArgumentException("列号越界");
        }
        String[] fragments = text.split("\\n", -1);
        if (fragments.length == 1) {
            String updated = currentLine.substring(0, column - 1) + text + currentLine.substring(column - 1);
            lines.set(index, updated);
        } else {
            List<String> newLines = new ArrayList<>();
            newLines.add(currentLine.substring(0, column - 1) + fragments[0]);
            for (int i = 1; i < fragments.length - 1; i++) {
                newLines.add(fragments[i]);
            }
            newLines.add(fragments[fragments.length - 1] + currentLine.substring(column - 1));
            lines.remove(index);
            lines.addAll(index, newLines);
        }
        modified = true;
    }

    @Override
    public void delete(int line, int column, int length) {
        // 检查行号越界
        if (line < 1 || line > lines.size()) {
            throw new IllegalArgumentException("行号越界");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("删除长度应为正数");
        }
        int index = line - 1;
        String currentLine = lines.get(index);
        // 检查列号越界（delete 操作列号不能超过行的长度，因为要删除的字符必须存在）
        if (column < 1 || column > currentLine.length()) {
            throw new IllegalArgumentException("列号越界");
        }
        // 检查删除长度是否超出行尾
        if (column - 1 + length > currentLine.length()) {
            throw new IllegalArgumentException("删除长度超出行尾");
        }
        String updated = currentLine.substring(0, column - 1) + currentLine.substring(column - 1 + length);
        lines.set(index, updated);
        modified = true;
    }

    @Override
    public void replace(int line, int column, int length, String text) {
        delete(line, column, length);
        insert(line, column, text);
        modified = true;
    }

    @Override
    public String show(Integer startLine, Integer endLine) {
        if (lines.isEmpty()) {
            return "";
        }
        int from = startLine == null ? 1 : startLine;
        int to = endLine == null ? lines.size() : endLine;
        if (from < 1 || to < from || to > lines.size()) {
            throw new IllegalArgumentException("行号范围不合法");
        }
        return IntStream.rangeClosed(from, to)
                .mapToObj(i -> i + ": " + lines.get(i - 1))
                .collect(Collectors.joining(System.lineSeparator()));
    }

    @Override
    public boolean isModified() {
        return modified;
    }

    @Override
    public void setModified(boolean modified) {
        this.modified = modified;
    }

    @Override
    public List<String> snapshot() {
        return new ArrayList<>(lines);
    }

    @Override
    public void restore(List<String> lines) {
        this.lines = new ArrayList<>(lines == null ? Collections.emptyList() : lines);
    }

    private void ensureExistingPosition(int line, int column) {
        if (line < 1 || line > lines.size()) {
            throw new IllegalArgumentException("行号越界");
        }
        if (column < 1 || column > lines.get(line - 1).length() + 1) {
            throw new IllegalArgumentException("列号越界");
        }
    }

    private void ensureInsertPosition(int line, int column) {
        if (line < 1 || (line > lines.size() && !(lines.isEmpty() && line == 1))) {
            throw new IllegalArgumentException("行号越界");
        }
        if (column < 1) {
            throw new IllegalArgumentException("列号越界");
        }
        if (!lines.isEmpty() && column > lines.get(line - 1).length() + 1) {
            throw new IllegalArgumentException("列号越界");
        }
        if (lines.isEmpty() && (line != 1 || column != 1)) {
            throw new IllegalArgumentException("空文件只能在1:1位置插入");
        }
    }
}

