package com.texteditor.logging;

import com.texteditor.event.Event;
import com.texteditor.event.EventBus;
import com.texteditor.event.EventType;
import com.texteditor.event.SimpleEventBus;
import com.texteditor.support.ConsoleLoggingExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(ConsoleLoggingExtension.class)
class LoggingServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("commands log-on + append: produce .filename.log entry")
    void writesLogEntryWhenCommandExecuted() throws IOException {
        EventBus eventBus = new SimpleEventBus();
        LoggingService loggingService = new LoggingService(eventBus);
        Path file = tempDir.resolve("lab.txt");
        Files.writeString(file, "# log\ninitial", StandardCharsets.UTF_8);

        loggingService.enable(file);

        Map<String, Object> payload = new HashMap<>();
        payload.put("command", "append");
        payload.put("args", "\"test line\"");
        payload.put("file", file);
        eventBus.publish(new Event(EventType.COMMAND_EXECUTED, payload));

        Path logFile = loggingService.resolveLogPath(file);
        String logContent = Files.readString(logFile, StandardCharsets.UTF_8);
        assertTrue(logContent.contains("append \"test line\""));
    }
}

