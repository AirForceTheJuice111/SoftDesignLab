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

import static org.junit.jupiter.api.Assertions.*;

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

        WorkspaceMemento snapshot = workspace.saveState();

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

    @Test
    @DisplayName("command init: create new buffer with optional log")
    void initFileCreatesNewBuffer() throws IOException {
        Path newFile = tempDir.resolve("new.txt");
        
        WorkspaceFile created = workspace.initFile(newFile.toString(), false);
        
        assertEquals(newFile.toAbsolutePath().normalize(), created.getPath());
        assertTrue(workspace.getActiveFile().isPresent());
        assertEquals(newFile.toAbsolutePath().normalize(), workspace.getActiveFile().get().getPath());
        assertTrue(created.getEditor().isModified());
        assertTrue(created.getEditor().snapshot().isEmpty()); // New buffer without with-log is empty
    }

    @Test
    @DisplayName("command init with-log: create buffer with # log header")
    void initFileWithLogCreatesBufferWithLogHeader() throws IOException {
        Path newFile = tempDir.resolve("logfile.txt");
        
        WorkspaceFile created = workspace.initFile(newFile.toString(), true);
        
        assertEquals("# log", created.getEditor().snapshot().get(0));
        assertTrue(created.isLoggingEnabled());
    }

    @Test
    @DisplayName("command init: throw when file exists")
    void initFileThrowsWhenFileExists() throws IOException {
        Path existing = tempDir.resolve("exists.txt");
        Files.writeString(existing, "content");
        
        assertThrows(IOException.class, () -> workspace.initFile(existing.toString(), false));
    }

    @Test
    @DisplayName("command save: save file and clear modified flag")
    void saveFileClearsModifiedFlag() throws IOException {
        Path file = tempDir.resolve("save.txt");
        Files.writeString(file, "original", StandardCharsets.UTF_8);
        
        workspace.loadFile(file.toString());
        workspace.getActiveEditor().append("new line");
        assertTrue(workspace.getActiveEditor().isModified());
        
        workspace.saveFile(file.toString());
        
        assertFalse(workspace.getActiveEditor().isModified());
        String content = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(content.contains("new line"));
    }

    @Test
    @DisplayName("command save all: save all open files")
    void saveAllFilesSavesAllOpenFiles() throws IOException {
        Path file1 = tempDir.resolve("all1.txt");
        Path file2 = tempDir.resolve("all2.txt");
        Files.writeString(file1, "one", StandardCharsets.UTF_8);
        Files.writeString(file2, "two", StandardCharsets.UTF_8);
        
        workspace.loadFile(file1.toString());
        workspace.getActiveEditor().append("modified1");
        workspace.loadFile(file2.toString());
        workspace.getActiveEditor().append("modified2");
        
        workspace.saveAllFiles();
        
        assertFalse(workspace.getOpenFiles().get(0).getEditor().isModified());
        assertFalse(workspace.getOpenFiles().get(1).getEditor().isModified());
    }

    @Test
    @DisplayName("command edit: switch active file and update recent files")
    void switchActiveFileUpdatesRecentFiles() throws IOException {
        Path file1 = tempDir.resolve("switch1.txt");
        Path file2 = tempDir.resolve("switch2.txt");
        Path file3 = tempDir.resolve("switch3.txt");
        Files.writeString(file1, "one", StandardCharsets.UTF_8);
        Files.writeString(file2, "two", StandardCharsets.UTF_8);
        Files.writeString(file3, "three", StandardCharsets.UTF_8);
        
        workspace.loadFile(file1.toString());
        workspace.loadFile(file2.toString());
        workspace.loadFile(file3.toString());
        // Now file3 is active
        
        workspace.switchActiveFile(file1.toString());
        assertEquals(file1.toAbsolutePath().normalize(), workspace.getActiveFile().get().getPath());
        
        workspace.switchActiveFile(file2.toString());
        assertEquals(file2.toAbsolutePath().normalize(), workspace.getActiveFile().get().getPath());
    }

    @Test
    @DisplayName("command close: switch to recently used file after closing active file")
    void closeFileSwitchesToRecentlyUsedFile() throws IOException {
        Path file1 = tempDir.resolve("close1.txt");
        Path file2 = tempDir.resolve("close2.txt");
        Path file3 = tempDir.resolve("close3.txt");
        Files.writeString(file1, "one", StandardCharsets.UTF_8);
        Files.writeString(file2, "two", StandardCharsets.UTF_8);
        Files.writeString(file3, "three", StandardCharsets.UTF_8);
        
        // Load files in order
        workspace.loadFile(file1.toString()); // file1 becomes active and recent
        workspace.loadFile(file2.toString()); // file2 becomes active and recent
        workspace.loadFile(file3.toString()); // file3 becomes active and recent
        
        // Switch back to file1 (this makes file1 the most recently used)
        workspace.switchActiveFile(file1.toString()); // file1 becomes active and most recent
        
        // Close file1 (active file)
        workspace.closeFile(file1.toString(), true);
        
        // Should switch to file3 (the last file that was active before file1)
        assertTrue(workspace.getActiveFile().isPresent());
        assertEquals(file3.toAbsolutePath().normalize(), workspace.getActiveFile().get().getPath());
        assertEquals(2, workspace.getOpenFiles().size());
    }

    @Test
    @DisplayName("command close: switch to most recently used file via load/edit")
    void closeFileSwitchesToMostRecentlyUsedViaLoadOrEdit() throws IOException {
        Path file1 = tempDir.resolve("recent1.txt");
        Path file2 = tempDir.resolve("recent2.txt");
        Path file3 = tempDir.resolve("recent3.txt");
        Files.writeString(file1, "one", StandardCharsets.UTF_8);
        Files.writeString(file2, "two", StandardCharsets.UTF_8);
        Files.writeString(file3, "three", StandardCharsets.UTF_8);
        
        // Load all files
        workspace.loadFile(file1.toString());
        workspace.loadFile(file2.toString());
        workspace.loadFile(file3.toString());
        // file3 is active
        
        // Use edit to switch to file2 (makes file2 most recently used)
        workspace.switchActiveFile(file2.toString());
        // file2 is active and most recent
        
        // Use load to switch to file1 (makes file1 most recently used)
        workspace.loadFile(file1.toString());
        // file1 is active and most recent
        
        // Close file1
        workspace.closeFile(file1.toString(), true);
        
        // Should switch to file2 (the most recently used before file1)
        assertTrue(workspace.getActiveFile().isPresent());
        assertEquals(file2.toAbsolutePath().normalize(), workspace.getActiveFile().get().getPath());
    }

    @Test
    @DisplayName("command close: no switch when closing non-active file")
    void closeNonActiveFileDoesNotSwitch() throws IOException {
        Path file1 = tempDir.resolve("nonactive1.txt");
        Path file2 = tempDir.resolve("nonactive2.txt");
        Files.writeString(file1, "one", StandardCharsets.UTF_8);
        Files.writeString(file2, "two", StandardCharsets.UTF_8);
        
        workspace.loadFile(file1.toString());
        workspace.loadFile(file2.toString());
        // file2 is active
        
        workspace.closeFile(file1.toString(), true);
        
        // file2 should still be active
        assertTrue(workspace.getActiveFile().isPresent());
        assertEquals(file2.toAbsolutePath().normalize(), workspace.getActiveFile().get().getPath());
    }

    @Test
    @DisplayName("command close: active file becomes null when closing last file")
    void closeLastFileMakesActiveFileNull() throws IOException {
        Path file = tempDir.resolve("last.txt");
        Files.writeString(file, "content", StandardCharsets.UTF_8);
        
        workspace.loadFile(file.toString());
        assertTrue(workspace.getActiveFile().isPresent());
        
        workspace.closeFile(file.toString(), true);
        
        assertTrue(workspace.getActiveFile().isEmpty());
        assertEquals(0, workspace.getOpenFiles().size());
    }

    @Test
    @DisplayName("command log-off: disable logging for file")
    void disableLoggingTurnsOffLogging() throws IOException {
        Path file = tempDir.resolve("logoff.txt");
        Files.writeString(file, "# log\ncontent", StandardCharsets.UTF_8);
        
        workspace.loadFile(file.toString());
        assertTrue(workspace.getOpenFiles().get(0).isLoggingEnabled());
        
        workspace.disableLogging(file.toString());
        
        assertFalse(workspace.getOpenFiles().get(0).isLoggingEnabled());
    }

    @Test
    @DisplayName("each editor has independent undo/redo state")
    void eachEditorHasIndependentUndoRedoState() throws IOException {
        Path file1 = tempDir.resolve("undo1.txt");
        Path file2 = tempDir.resolve("undo2.txt");
        Files.writeString(file1, "original1", StandardCharsets.UTF_8);
        Files.writeString(file2, "original2", StandardCharsets.UTF_8);
        
        WorkspaceFile wf1 = workspace.loadFile(file1.toString());
        WorkspaceFile wf2 = workspace.loadFile(file2.toString());
        
        // Verify each file has its own CommandHistory instance
        assertNotSame(wf1.getCommandHistory(), wf2.getCommandHistory());
        
        // Create commands for each file
        com.texteditor.command.commands.AppendCommand cmd1 = 
            new com.texteditor.command.commands.AppendCommand(wf1, "modified1");
        com.texteditor.command.commands.AppendCommand cmd2 = 
            new com.texteditor.command.commands.AppendCommand(wf2, "modified2");
        
        // Execute commands
        cmd1.execute();
        wf1.getCommandHistory().record(cmd1);
        cmd2.execute();
        wf2.getCommandHistory().record(cmd2);
        
        // Verify both files are modified
        assertEquals("original1\nmodified1", String.join("\n", wf1.getEditor().snapshot()));
        assertEquals("original2\nmodified2", String.join("\n", wf2.getEditor().snapshot()));
        
        // Undo on file2 should only affect file2
        assertTrue(wf2.getCommandHistory().undo());
        assertEquals("original2", String.join("\n", wf2.getEditor().snapshot()));
        // file1 should remain unchanged
        assertEquals("original1\nmodified1", String.join("\n", wf1.getEditor().snapshot()));
        
        // Undo on file1 should only affect file1
        assertTrue(wf1.getCommandHistory().undo());
        assertEquals("original1", String.join("\n", wf1.getEditor().snapshot()));
        // file2 should remain unchanged
        assertEquals("original2", String.join("\n", wf2.getEditor().snapshot()));
    }
}

