package com.texteditor.workspace;

import com.texteditor.editor.Editor;
import com.texteditor.event.EventBus;
import com.texteditor.event.SimpleEventBus;
import com.texteditor.logging.LoggingService;
import com.texteditor.support.ConsoleLoggingExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(ConsoleLoggingExtension.class)
class WorkspaceImplTest {

    @TempDir
    Path tempDir;

    private Workspace workspace;

    @BeforeEach
    void setUp() {
        EventBus eventBus = new SimpleEventBus();
        LoggingService loggingService = new LoggingService(eventBus);
        Path stateFile = tempDir.resolve(".workspace_state");
        workspace = new WorkspaceImpl(eventBus, loggingService, stateFile);
    }

    @Test
    @DisplayName("commands load + append: track active file and modified flag")
    void loadFileTracksActivityAndModification() throws IOException {
        Path file = tempDir.resolve("notes.txt");
        Files.writeString(file, "line1\nline2", StandardCharsets.UTF_8);

        WorkspaceFile workspaceFile = workspace.loadFile(file.toString());

        assertEquals(file.toAbsolutePath().normalize(), workspaceFile.getPath());
        assertEquals(1, workspace.getOpenFiles().size());
        assertTrue(workspace.getActiveFile().isPresent());

        Editor editor = workspace.getActiveEditor();
        editor.append("line3");
        assertTrue(editor.isModified());
    }

    @Test
    @DisplayName("commands saveState/loadState: restore files, active file, logging flag")
    void saveStateAndLoadStateRestoreFilesAndFlags() throws IOException {
        Path fileOne = tempDir.resolve("one.txt");
        Path fileTwo = tempDir.resolve("two.txt");
        Files.writeString(fileOne, "first", StandardCharsets.UTF_8);
        Files.writeString(fileTwo, "second", StandardCharsets.UTF_8);

        workspace.loadFile(fileOne.toString());
        workspace.enableLogging(fileOne.toString());
        workspace.loadFile(fileTwo.toString());
        workspace.getActiveEditor().append("updated");

        Memento snapshot = workspace.saveState();

        EventBus newBus = new SimpleEventBus();
        LoggingService newLogging = new LoggingService(newBus);
        Workspace restored = new WorkspaceImpl(newBus, newLogging, tempDir.resolve(".restored"));
        restored.loadState(snapshot);

        assertEquals(2, restored.getOpenFiles().size());
        assertEquals(fileTwo.toAbsolutePath().normalize(), restored.getActiveFile().get().getPath());

        WorkspaceFile restoredFileOne = restored.getOpenFiles().stream()
                .filter(f -> f.getPath().equals(fileOne.toAbsolutePath().normalize()))
                .findFirst()
                .orElseThrow();
        assertTrue(restoredFileOne.isLoggingEnabled());
    }
}

