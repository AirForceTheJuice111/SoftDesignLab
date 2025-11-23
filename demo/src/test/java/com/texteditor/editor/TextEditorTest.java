package com.texteditor.editor;

import com.texteditor.support.ConsoleLoggingExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(ConsoleLoggingExtension.class)
class TextEditorTest {

    @Test
    @DisplayName("command append: add line at file tail")
    void appendAddsLine() {
        TextEditor editor = new TextEditor();
        editor.append("hello");
        editor.append("world");
        assertEquals(List.of("hello", "world"), editor.snapshot());
    }

    @Test
    @DisplayName("command insert: insert text at line:col")
    void insertWithinLine() {
        TextEditor editor = new TextEditor(List.of("abcd"));
        editor.insert(1, 3, "ZZ");
        assertEquals(List.of("abZZcd"), editor.snapshot());
    }

    @Test
    @DisplayName("command delete: remove len chars from line")
    void deleteRange() {
        TextEditor editor = new TextEditor(List.of("hello world"));
        editor.delete(1, 7, 5);
        assertEquals(List.of("hello "), editor.snapshot());
    }

    @Test
    @DisplayName("command replace: delete then insert text")
    void replaceRange() {
        TextEditor editor = new TextEditor(List.of("fast fox"));
        editor.replace(1, 1, 4, "slow");
        assertEquals(List.of("slow fox"), editor.snapshot());
    }

    @Test
    @DisplayName("command show: print line range")
    void showRange() {
        TextEditor editor = new TextEditor(List.of("a", "b", "c"));
        String output = editor.show(1, 2);
        assertEquals("1: a" + System.lineSeparator() + "2: b", output);
    }

    @Test
    @DisplayName("command insert: throw when line/col out of range")
    void insertOutOfBoundsThrows() {
        TextEditor editor = new TextEditor(List.of("abc"));
        assertThrows(IllegalArgumentException.class, () -> editor.insert(2, 1, "x"));
    }

    @Test
    @DisplayName("decorator NormalizedEditor: normalize line separators")
    void normalizedDecoratorUnifiesLineSeparators() {
        Editor editor = new NormalizedEditorDecorator(new TextEditor());
        editor.append("line1\r\nline2");
        assertEquals(List.of("line1\nline2"), editor.snapshot());
    }
}

