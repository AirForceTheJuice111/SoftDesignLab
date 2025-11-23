package com.texteditor.workspace;

/**
 * 标准备忘录对象，仅封装序列化后的工作区状态字符串。
 * 不暴露 WorkspaceImpl 的任何内部细节。
 */
public class WorkspaceMemento {

    private final String serializedState;

    public WorkspaceMemento(String serializedState) {
        this.serializedState = serializedState;
    }

    public String getSerializedState() {
        return serializedState;
    }
}





