package com.texteditor.workspace;

import com.texteditor.editor.Editor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public interface Workspace {
    WorkspaceFile loadFile(String filePath) throws IOException;

    WorkspaceFile initFile(String filePath, boolean withLog) throws IOException;

    void saveFile(String filePath) throws IOException;

    void saveAllFiles() throws IOException;

    void closeFile(String filePath, boolean forceSave) throws IOException;

    WorkspaceFile switchActiveFile(String filePath);

    Optional<WorkspaceFile> getActiveFile();

    List<WorkspaceFile> getOpenFiles();

    Editor getActiveEditor();

    void enableLogging(String filePath) throws IOException;

    void disableLogging(String filePath);

    WorkspaceMemento saveState();

    void loadState(WorkspaceMemento memento) throws IOException;

    Path getStateFilePath();
}

