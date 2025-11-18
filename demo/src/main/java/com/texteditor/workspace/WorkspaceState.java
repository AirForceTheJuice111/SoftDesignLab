package com.texteditor.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

public class WorkspaceState {
    private final Path activeFile;
    private final List<Entry> entries;

    public WorkspaceState(Path activeFile, List<Entry> entries) {
        this.activeFile = activeFile;
        this.entries = entries == null ? List.of() : List.copyOf(entries);
    }

    public Path getActiveFile() {
        return activeFile;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public String serialize() {
        StringJoiner joiner = new StringJoiner(System.lineSeparator());
        if (activeFile != null) {
            joiner.add("ACTIVE=" + activeFile);
        }
        for (Entry entry : entries) {
            joiner.add(String.format("FILE=%s|%s|%s",
                    entry.path(),
                    entry.modified(),
                    entry.loggingEnabled()));
        }
        return joiner.toString();
    }

    public static WorkspaceState deserialize(String raw) {
        if (raw == null || raw.isBlank()) {
            return new WorkspaceState(null, List.of());
        }
        Path active = null;
        List<Entry> entries = new ArrayList<>();
        for (String line : raw.split("\\R")) {
            if (line.startsWith("ACTIVE=")) {
                active = Path.of(line.substring("ACTIVE=".length()));
            } else if (line.startsWith("FILE=")) {
                String data = line.substring("FILE=".length());
                String[] parts = data.split("\\|");
                if (parts.length >= 3) {
                    Path path = Path.of(parts[0]);
                    boolean modified = Boolean.parseBoolean(parts[1]);
                    boolean logging = Boolean.parseBoolean(parts[2]);
                    entries.add(new Entry(path, modified, logging));
                }
            }
        }
        return new WorkspaceState(active, entries);
    }

    public record Entry(Path path, boolean modified, boolean loggingEnabled) {
        public Entry {
            Objects.requireNonNull(path, "path");
        }
    }
}

