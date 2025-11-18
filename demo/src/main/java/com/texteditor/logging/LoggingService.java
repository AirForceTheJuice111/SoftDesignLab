package com.texteditor.logging;

import com.texteditor.event.Event;
import com.texteditor.event.EventBus;
import com.texteditor.event.EventType;
import com.texteditor.event.Observer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class LoggingService implements Observer {
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final EventBus eventBus;
    private final Map<Path, LogChannel> channels = new HashMap<>();

    public LoggingService(EventBus eventBus) {
        this.eventBus = eventBus;
        this.eventBus.subscribe(EventType.COMMAND_EXECUTED, this);
    }

    public void enable(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        LogChannel channel = channels.computeIfAbsent(file, LogChannel::new);
        channel.enabled = true;
        channel.ensureSessionStarted();
    }

    public void disable(Path file) {
        Objects.requireNonNull(file, "file");
        LogChannel channel = channels.get(file);
        if (channel != null) {
            channel.enabled = false;
        }
    }

    public String readLog(Path file) throws IOException {
        Path logFile = resolveLogPath(file);
        if (!Files.exists(logFile)) {
            return "";
        }
        return Files.readString(logFile, StandardCharsets.UTF_8);
    }

    public Path resolveLogPath(Path file) {
        Path parent = file.getParent();
        String fileName = file.getFileName() == null ? file.toString() : file.getFileName().toString();
        String logName = "." + fileName + ".log";
        return parent == null ? Path.of(logName) : parent.resolve(logName);
    }

    @Override
    public void update(Event event) {
        if (event.getType() != EventType.COMMAND_EXECUTED) {
            return;
        }
        Object fileObj = event.getPayload().get("file");
        if (!(fileObj instanceof Path path)) {
            return;
        }
        LogChannel channel = channels.get(path);
        if (channel == null || !channel.enabled) {
            return;
        }
        String command = (String) event.getPayload().getOrDefault("command", "");
        String args = (String) event.getPayload().getOrDefault("args", "");
        String line = String.format("%s %s %s", FORMATTER.format(event.getTimestamp()), command, args).trim();
        try {
            channel.ensureSessionStarted();
            Files.writeString(channel.logFile, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    Files.exists(channel.logFile) ? StandardOpenOption.APPEND : StandardOpenOption.CREATE);
        } catch (IOException e) {
            System.err.println("[日志] 写入失败: " + e.getMessage());
        }
    }

    private class LogChannel {
        private final Path logFile;
        private boolean enabled;
        private boolean sessionStarted;

        private LogChannel(Path file) {
            this.logFile = resolveLogPath(file);
        }

        private void ensureSessionStarted() throws IOException {
            if (!sessionStarted) {
                String header = "session start at " + FORMATTER.format(java.time.Instant.now());
                Files.writeString(logFile, header + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                sessionStarted = true;
            }
        }
    }
}

