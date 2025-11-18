package com.texteditor.editor;

import java.util.List;

public interface Editor {
    void append(String text);

    void insert(int line, int column, String text);

    void delete(int line, int column, int length);

    void replace(int line, int column, int length, String text);

    String show(Integer startLine, Integer endLine);

    boolean isModified();

    void setModified(boolean modified);

    List<String> snapshot();

    void restore(List<String> lines);
}

