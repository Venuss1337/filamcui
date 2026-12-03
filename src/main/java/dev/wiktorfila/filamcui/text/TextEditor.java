package dev.wiktorfila.filamcui.text;

import java.text.BreakIterator;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Objects;
import java.util.function.IntPredicate;

/**
 * The editing model of a single-line text field, independent of fonts and drawing.
 *
 * <h2>Positions</h2>
 * Positions are UTF-16 indices between characters, from 0 to {@code length()}. The caret and the selection anchor
 * are always on grapheme cluster boundaries, so the caret never lands inside a surrogate pair or between a letter
 * and its combining accent, and one Backspace deletes what the player sees as one character.
 *
 * <h2>Selection</h2>
 * The selection runs from the anchor to the caret. Moving with Shift held keeps the anchor; moving without it
 * collapses the selection. Typing replaces the selection.
 *
 * <h2>Words</h2>
 * Word movement and deletion use {@link BreakIterator#getWordInstance}, skipping spaces and punctuation the way
 * desktop text fields do: Ctrl+Left goes to the start of the previous word.
 *
 * <h2>Undo</h2>
 * Edits are recorded as snapshots. Consecutive single characters typed without moving the caret merge into one
 * step, so undo removes a typed word rather than one letter.
 */
public final class TextEditor {
    private static final int UNDO_LIMIT = 100;

    private final StringBuilder text = new StringBuilder();
    private int caret;
    private int anchor;
    private int maxLength = Integer.MAX_VALUE;
    private IntPredicate allowed = codepoint -> !Character.isISOControl(codepoint);
    private final Deque<Snapshot> undo = new ArrayDeque<>();
    private final Deque<Snapshot> redo = new ArrayDeque<>();
    private boolean typingRun;

    private record Snapshot(String text, int caret, int anchor) {}

    public TextEditor() {}

    public TextEditor(String initial) {
        setText(initial);
    }

    // Reading

    public String text() {
        return text.toString();
    }

    public int length() {
        return text.length();
    }

    public int caret() {
        return caret;
    }

    public int anchor() {
        return anchor;
    }

    public boolean hasSelection() {
        return caret != anchor;
    }

    public int selectionStart() {
        return Math.min(caret, anchor);
    }

    public int selectionEnd() {
        return Math.max(caret, anchor);
    }

    public String selectedText() {
        return text.substring(selectionStart(), selectionEnd());
    }

    // Configuration

    /** The most UTF-16 characters the text may hold. Longer insertions are cut at a grapheme boundary. */
    public void setMaxLength(int value) {
        if (value < 0) throw new IllegalArgumentException("Maximum length must not be negative");
        maxLength = value;
    }

    /** Which code points may be inserted. Control characters are never allowed. */
    public void setFilter(IntPredicate filter) {
        IntPredicate base = codepoint -> !Character.isISOControl(codepoint);
        allowed = filter == null ? base : base.and(filter);
    }

    /** Replaces the text without recording undo, placing the caret at the end. For values set by code. */
    public void setText(String value) {
        Objects.requireNonNull(value);
        text.setLength(0);
        text.append(value);
        caret = anchor = text.length();
        undo.clear();
        redo.clear();
        typingRun = false;
    }

    // Caret movement

    public void moveTo(int position, boolean extend) {
        caret = clampToBoundary(position);
        if (!extend) anchor = caret;
        typingRun = false;
    }

    public void moveLeft(boolean word, boolean extend) {
        if (hasSelection() && !extend) {
            moveTo(selectionStart(), false);
            return;
        }
        moveTo(word ? previousWord(caret) : previousCluster(caret), extend);
    }

    public void moveRight(boolean word, boolean extend) {
        if (hasSelection() && !extend) {
            moveTo(selectionEnd(), false);
            return;
        }
        moveTo(word ? nextWord(caret) : nextCluster(caret), extend);
    }

    public void moveHome(boolean extend) {
        moveTo(0, extend);
    }

    public void moveEnd(boolean extend) {
        moveTo(text.length(), extend);
    }

    public void selectAll() {
        anchor = 0;
        caret = text.length();
        typingRun = false;
    }

    /** Selects the word around a position, as a double click does. */
    public void selectWord(int position) {
        int at = clampToBoundary(position);
        BreakIterator words = wordIterator();
        int end = words.following(Math.min(at, Math.max(0, text.length() - 1)));
        if (end == BreakIterator.DONE) end = text.length();
        int start = words.previous();
        if (start == BreakIterator.DONE) start = 0;
        anchor = start;
        caret = end;
        typingRun = false;
    }

    // Editing

    /**
     * Inserts text at the caret, replacing the selection. Characters the filter rejects are dropped. Returns true
     * when the text changed.
     */
    public boolean insert(String input) {
        StringBuilder accepted = new StringBuilder(input.length());
        input.codePoints().filter(allowed).forEach(accepted::appendCodePoint);
        if (accepted.isEmpty() && !hasSelection()) return false;
        int room = maxLength - (text.length() - (selectionEnd() - selectionStart()));
        String insertion = fitToLength(accepted.toString(), Math.max(0, room));
        if (insertion.isEmpty() && !hasSelection()) return false;

        boolean singleCharacter = insertion.codePointCount(0, insertion.length()) == 1 && !hasSelection()
            && !Character.isWhitespace(insertion.codePointAt(0));
        if (!(typingRun && singleCharacter)) record();
        typingRun = singleCharacter;

        int start = selectionStart();
        text.replace(start, selectionEnd(), insertion);
        caret = anchor = start + insertion.length();
        redo.clear();
        return true;
    }

    /** Deletes the selection, or the cluster or word before the caret. Returns true when the text changed. */
    public boolean deleteBackward(boolean word) {
        if (hasSelection()) return deleteSelection();
        if (caret == 0) return false;
        int start = word ? previousWord(caret) : previousCluster(caret);
        return deleteRange(start, caret);
    }

    /** Deletes the selection, or the cluster or word after the caret. */
    public boolean deleteForward(boolean word) {
        if (hasSelection()) return deleteSelection();
        if (caret == text.length()) return false;
        int end = word ? nextWord(caret) : nextCluster(caret);
        return deleteRange(caret, end);
    }

    public boolean deleteSelection() {
        if (!hasSelection()) return false;
        return deleteRange(selectionStart(), selectionEnd());
    }

    private boolean deleteRange(int start, int end) {
        if (start >= end) return false;
        record();
        typingRun = false;
        text.delete(start, end);
        caret = anchor = start;
        redo.clear();
        return true;
    }

    public boolean undo() {
        if (undo.isEmpty()) return false;
        redo.push(current());
        restore(undo.pop());
        return true;
    }

    public boolean redo() {
        if (redo.isEmpty()) return false;
        undo.push(current());
        restore(redo.pop());
        return true;
    }

    private void record() {
        undo.push(current());
        while (undo.size() > UNDO_LIMIT) undo.removeLast();
    }

    private Snapshot current() {
        return new Snapshot(text.toString(), caret, anchor);
    }

    private void restore(Snapshot snapshot) {
        text.setLength(0);
        text.append(snapshot.text());
        caret = snapshot.caret();
        anchor = snapshot.anchor();
        typingRun = false;
    }

    // Boundaries

    private int clampToBoundary(int position) {
        int clamped = Math.clamp(position, 0, text.length());
        if (clamped == 0 || clamped == text.length()) return clamped;
        BreakIterator clusters = clusterIterator();
        return clusters.isBoundary(clamped) ? clamped : clusters.preceding(clamped);
    }

    private int previousCluster(int position) {
        if (position <= 0) return 0;
        int previous = clusterIterator().preceding(position);
        return previous == BreakIterator.DONE ? 0 : previous;
    }

    private int nextCluster(int position) {
        if (position >= text.length()) return text.length();
        int next = clusterIterator().following(position);
        return next == BreakIterator.DONE ? text.length() : next;
    }

    /** Start of the word before the position, skipping any spaces and punctuation in between. */
    private int previousWord(int position) {
        BreakIterator words = wordIterator();
        int boundary = position;
        while (boundary > 0) {
            boundary = words.preceding(boundary);
            if (boundary == BreakIterator.DONE) return 0;
            if (boundary < text.length() && Character.isLetterOrDigit(text.codePointAt(boundary))) return boundary;
        }
        return 0;
    }

    /** End of the word after the position, skipping any spaces and punctuation first. */
    private int nextWord(int position) {
        BreakIterator words = wordIterator();
        int boundary = position;
        while (boundary < text.length()) {
            int next = words.following(boundary);
            if (next == BreakIterator.DONE) return text.length();
            if (Character.isLetterOrDigit(text.codePointBefore(next))) return next;
            boundary = next;
        }
        return text.length();
    }

    private BreakIterator clusterIterator() {
        BreakIterator clusters = BreakIterator.getCharacterInstance(Locale.ROOT);
        clusters.setText(text.toString());
        return clusters;
    }

    private BreakIterator wordIterator() {
        BreakIterator words = BreakIterator.getWordInstance(Locale.ROOT);
        words.setText(text.toString());
        return words;
    }

    /** The longest prefix of {@code value} that fits in {@code room} characters without splitting a cluster. */
    private static String fitToLength(String value, int room) {
        if (value.length() <= room) return value;
        BreakIterator clusters = BreakIterator.getCharacterInstance(Locale.ROOT);
        clusters.setText(value);
        int end = clusters.preceding(room + 1);
        return value.substring(0, Math.max(0, end == BreakIterator.DONE ? 0 : end));
    }
}
