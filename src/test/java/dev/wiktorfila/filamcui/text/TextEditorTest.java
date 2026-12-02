package dev.wiktorfila.filamcui.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TextEditorTest {
    @Test
    void typingReplacesTheSelectionAndUndoRemovesWholeWords() {
        TextEditor editor = new TextEditor();
        for (char c : "hello".toCharArray()) editor.insert(String.valueOf(c));
        editor.insert(" ");
        for (char c : "world".toCharArray()) editor.insert(String.valueOf(c));
        assertEquals("hello world", editor.text());
        editor.undo();
        assertEquals("hello ", editor.text());
        editor.undo();
        assertEquals("hello", editor.text());
        editor.redo();
        assertEquals("hello ", editor.text());

        editor.setText("abc");
        editor.selectAll();
        editor.insert("x");
        assertEquals("x", editor.text());
    }

    @Test
    void caretMovesByGraphemeClustersAndNeverSplitsThem() {
        // "e" + combining acute, then an emoji outside the BMP (a surrogate pair).
        String text = "é😀z";
        TextEditor editor = new TextEditor(text);
        editor.moveLeft(false, false);
        assertEquals(text.length() - 1, editor.caret());
        editor.moveLeft(false, false);
        assertEquals(2, editor.caret());
        editor.moveLeft(false, false);
        assertEquals(0, editor.caret());
        editor.moveTo(1, false);
        assertEquals(0, editor.caret(), "a position inside a cluster snaps to its start");
        editor.moveEnd(false);
        editor.deleteBackward(false);
        editor.deleteBackward(false);
        assertEquals("é", editor.text());
    }

    @Test
    void wordMovementSkipsSpacesAndPunctuation() {
        TextEditor editor = new TextEditor("one, two  three");
        editor.moveLeft(true, false);
        assertEquals(10, editor.caret());
        editor.moveLeft(true, false);
        assertEquals(5, editor.caret());
        editor.moveRight(true, false);
        assertEquals(8, editor.caret());
        editor.moveEnd(false);
        editor.deleteBackward(true);
        assertEquals("one, two  ", editor.text());
    }

    @Test
    void shiftExtendsTheSelectionAndPlainMovementCollapsesIt() {
        TextEditor editor = new TextEditor("select me");
        editor.moveHome(false);
        editor.moveRight(true, true);
        assertEquals("select", editor.selectedText());
        editor.moveRight(false, false);
        assertFalse(editor.hasSelection());
        assertEquals(6, editor.caret());
        editor.selectWord(8);
        assertEquals("me", editor.selectedText());
    }

    @Test
    void filtersAndLengthLimitsApplyToInsertion() {
        TextEditor editor = new TextEditor();
        editor.setFilter(Character::isDigit);
        editor.setMaxLength(4);
        assertTrue(editor.insert("12ab345"));
        assertEquals("1234", editor.text());
        assertFalse(editor.insert("9"));
        editor.insert("\n");
        assertEquals("1234", editor.text());
    }
}
