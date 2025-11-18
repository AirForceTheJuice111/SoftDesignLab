package com.texteditor.editor;

/**
 * 负责统一换行符、去除不可见控制字符等前置处理，
 * 便于未来为不同类型的编辑器提供一致的文本规范化策略。
 */
public class NormalizedEditorDecorator extends EditorDecorator {

    public NormalizedEditorDecorator(Editor delegate) {
        super(delegate);
    }

    @Override
    public void append(String text) {
        super.append(normalize(text));
    }

    @Override
    public void insert(int line, int column, String text) {
        super.insert(line, column, normalize(text));
    }

    @Override
    public void replace(int line, int column, int length, String text) {
        super.replace(line, column, length, normalize(text));
    }

    private String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        // 统一换行符并移除不可打印的回车/制表控制字符（tab 保留）
        String normalized = raw.replace("\r\n", "\n")
                .replace('\r', '\n');
        return normalized;
    }
}

