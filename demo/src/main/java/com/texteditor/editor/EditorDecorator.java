package com.texteditor.editor;

/**
 * 装饰器基类，允许在不修改具体 Editor 实现的情况下扩展行为。
 * 未来可将文本编辑器、XML 编辑器等不同实现通过装饰器进行统一包装，
 * 添加日志、格式化、校验等横切能力。
 */
public abstract class EditorDecorator implements Editor {
    protected final Editor delegate;

    protected EditorDecorator(Editor delegate) {
        this.delegate = delegate;
    }

    @Override
    public void append(String text) {
        delegate.append(text);
    }

    @Override
    public void insert(int line, int column, String text) {
        delegate.insert(line, column, text);
    }

    @Override
    public void delete(int line, int column, int length) {
        delegate.delete(line, column, length);
    }

    @Override
    public void replace(int line, int column, int length, String text) {
        delegate.replace(line, column, length, text);
    }

    @Override
    public String show(Integer startLine, Integer endLine) {
        return delegate.show(startLine, endLine);
    }

    @Override
    public boolean isModified() {
        return delegate.isModified();
    }

    @Override
    public void setModified(boolean modified) {
        delegate.setModified(modified);
    }

    @Override
    public java.util.List<String> snapshot() {
        return delegate.snapshot();
    }

    @Override
    public void restore(java.util.List<String> lines) {
        delegate.restore(lines);
    }
}

