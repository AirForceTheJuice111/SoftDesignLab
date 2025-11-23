package com.texteditor.workspace;

import java.util.ArrayList;
import java.util.List;

/**
 * 备忘录管理者，负责保存和提供 WorkspaceMemento。
 * 当前实现只关心最近一次快照，但保留历史列表便于拓展。
 */
public class WorkspaceCaretaker {

    private final List<WorkspaceMemento> history = new ArrayList<>();

    public void saveState(WorkspaceMemento memento) {
        if (memento != null) {
            history.add(memento);
        }
    }

    public WorkspaceMemento getLatestState() {
        if (history.isEmpty()) {
            return null;
        }
        return history.get(history.size() - 1);
    }

    public WorkspaceMemento popPreviousState() {
        if (history.isEmpty()) {
            return null;
        }
        return history.remove(history.size() - 1);
    }
}





