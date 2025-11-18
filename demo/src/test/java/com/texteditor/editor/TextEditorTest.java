package com.texteditor.editor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TextEditorTest {

    @Test
    void appendAddsLine() {
        TextEditor editor = new TextEditor();
        editor.append("hello");
        editor.append("world");
        assertEquals(List.of("hello", "world"), editor.snapshot());
    }

    @Test
    void insertWithinLine() {
        TextEditor editor = new TextEditor(List.of("abcd"));
        editor.insert(1, 3, "ZZ");
        assertEquals(List.of("abZZcd"), editor.snapshot());
    }

    @Test
    void deleteRange() {
        TextEditor editor = new TextEditor(List.of("hello world"));
        editor.delete(1, 7, 5);
        assertEquals(List.of("hello "), editor.snapshot());
    }

    @Test
    void replaceRange() {
        TextEditor editor = new TextEditor(List.of("fast fox"));
        editor.replace(1, 1, 4, "slow");
        assertEquals(List.of("slow fox"), editor.snapshot());
    }

    @Test
    void showRange() {
        TextEditor editor = new TextEditor(List.of("a", "b", "c"));
        String output = editor.show(1, 2);
        assertEquals("1: a" + System.lineSeparator() + "2: b", output);
    }

    @Test
    void insertOutOfBoundsThrows() {
        TextEditor editor = new TextEditor(List.of("abc"));
        assertThrows(IllegalArgumentException.class, () -> editor.insert(2, 1, "x"));
    }

    @Test
    void normalizedDecoratorUnifiesLineSeparators() {
        Editor editor = new NormalizedEditorDecorator(new TextEditor());
        editor.append("line1\r\nline2");
        assertEquals(List.of("line1\nline2"), editor.snapshot());
    }
}

