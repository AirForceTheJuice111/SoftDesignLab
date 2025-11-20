package com.texteditor.support;

import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Prints readable test progress to the console.
 */
public class ConsoleLoggingExtension implements BeforeTestExecutionCallback, TestWatcher {

    private final Map<String, Long> startTimes = new ConcurrentHashMap<>();

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        String id = getId(context);
        startTimes.put(id, System.currentTimeMillis());
        System.out.printf("[TEST] START  | %s%n", context.getDisplayName());
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        printResult(context, "PASS");
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        printResult(context, "FAIL (" + cause.getMessage() + ")");
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        printResult(context, "ABORT (" + (cause == null ? "" : cause.getMessage()) + ")");
    }

    private void printResult(ExtensionContext context, String status) {
        String id = getId(context);
        long duration = Optional.ofNullable(startTimes.remove(id))
                .map(start -> System.currentTimeMillis() - start)
                .orElse(0L);
        System.out.printf("[TEST] END    | %s -> %s (%d ms)%n", context.getDisplayName(), status, duration);
    }

    private String getId(ExtensionContext context) {
        return context.getUniqueId();
    }
}

