package dev.wiktorfila.filamcui.ui;

import static dev.wiktorfila.filamcui.components.Ui.button;
import static dev.wiktorfila.filamcui.components.Ui.column;
import static dev.wiktorfila.filamcui.components.Ui.row;
import static dev.wiktorfila.filamcui.components.Ui.text;
import static dev.wiktorfila.filamcui.components.Ui.toggle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wiktorfila.filamcui.components.Button;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.Toggle;
import dev.wiktorfila.filamcui.internal.TextLayout;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.InteractionState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class UiRootTest {
    private long nanos;

    @BeforeAll
    static void metrics() {
        TextLayout.useHeadlessMetrics(true);
    }

    @AfterAll
    static void restore() {
        TextLayout.useHeadlessMetrics(false);
    }

    private void frame(UiRoot root) {
        nanos += 16_000_000L;
        root.frame(null, 300, 200, nanos, true);
    }

    private static float centerX(UiRoot root, Element<?> element) {
        var bounds = root.screenBounds(element);
        return bounds.x() + bounds.width() / 2;
    }

    private static float centerY(UiRoot root, Element<?> element) {
        var bounds = root.screenBounds(element);
        return bounds.y() + bounds.height() / 2;
    }

    private static void click(UiRoot root, Element<?> element) {
        float x = centerX(root, element);
        float y = centerY(root, element);
        root.pointerDown(x, y, PointerEvent.PRIMARY, 0, 1);
        root.pointerUp(x, y, PointerEvent.PRIMARY, 0);
    }

    @Test
    void clicksReachTheElementUnderThePointerAndOnlyCountWhenReleasedInside() {
        int[] clicks = {0};
        Button save = button("Save").onClick(() -> clicks[0]++);
        UiRoot root = UiRoot.headless(column(text("Title"), save).padding(10).gap(6));
        frame(root);
        frame(root);

        click(root, save);
        assertEquals(1, clicks[0]);

        // Press inside, drag away, release outside: no click, and the button saw the press while captured.
        root.pointerDown(centerX(root, save), centerY(root, save), PointerEvent.PRIMARY, 0, 1);
        assertTrue(save.isPressed());
        assertSame(save, root.captured());
        root.pointerMove(290, 190);
        root.pointerUp(290, 190, PointerEvent.PRIMARY, 0);
        assertEquals(1, clicks[0]);
        assertFalse(save.isPressed());
        assertNull(root.captured());
    }

    @Test
    void disabledControlsSwallowClicksWithoutActing() {
        int[] clicks = {0};
        Button outer = button("Outer").onClick(() -> clicks[0]++);
        Button inner = button("Inner").onClick(() -> clicks[0] += 10).disabled(true);
        UiRoot root = UiRoot.headless(column(outer, inner).padding(10));
        frame(root);
        frame(root);
        click(root, inner);
        assertEquals(0, clicks[0]);
        assertTrue(inner.isDisabled());
    }

    @Test
    void togglesFollowTheirBindingAndWriteUserChangesBack() {
        State<Boolean> enabled = State.of(false);
        boolean[] reported = {false};
        Toggle toggle = toggle().bind(enabled).onChange(value -> reported[0] = value);
        UiRoot root = UiRoot.headless(row(text("Notifications"), toggle).padding(8));
        frame(root);
        frame(root);
        assertFalse(InteractionState.CHECKED.in(toggle.states()));

        click(root, toggle);
        assertTrue(enabled.get());
        assertTrue(reported[0]);
        assertTrue(InteractionState.CHECKED.in(toggle.states()));

        // A change from elsewhere shows on the next frame and does not report as a user change.
        reported[0] = false;
        enabled.set(false);
        frame(root);
        assertFalse(InteractionState.CHECKED.in(toggle.states()));
        assertFalse(reported[0]);
    }

    @Test
    void tabMovesFocusInTreeOrderAndShowsTheRingOnlyForKeyboard() {
        Button first = button("First");
        Button second = button("Second");
        Toggle third = toggle();
        UiRoot root = UiRoot.headless(column(first, second, third).padding(8));
        frame(root);
        frame(root);

        root.keyPress(KeyPress.of(KeyPress.KEY_TAB));
        assertSame(first, root.focused());
        assertTrue(InteractionState.FOCUSED.in(first.states()));
        root.keyPress(KeyPress.of(KeyPress.KEY_TAB));
        root.keyPress(KeyPress.of(KeyPress.KEY_TAB));
        assertSame(third, root.focused());
        root.keyPress(new KeyPress(KeyPress.KEY_TAB, KeyPress.MOD_SHIFT, null, false));
        assertSame(second, root.focused());

        // A mouse click focuses without the ring.
        click(root, first);
        assertSame(first, root.focused());
        assertFalse(InteractionState.FOCUSED.in(first.states()));

        // Space activates the focused toggle.
        root.focus(third, true);
        root.keyPress(KeyPress.of(KeyPress.KEY_SPACE));
        assertTrue(third.value());
    }

    @Test
    void modalOverlaysBlockInputBeneathAndRestoreFocusWhenClosed() {
        int[] beneath = {0};
        int[] inside = {0};
        Button underneath = button("Beneath").onClick(() -> beneath[0]++).width(280).height(180);
        UiRoot root = UiRoot.headless(column(underneath));
        frame(root);
        frame(root);
        root.focus(underneath, true);

        Button confirm = button("Confirm").onClick(() -> inside[0]++);
        Overlay dialog = root.show(column(confirm).padding(10), OverlayPlacement.centered()).modal().scrim();
        frame(root);
        frame(root);

        // Clicking beside the dialog, over the button beneath, must not reach it.
        root.pointerDown(5, 5, PointerEvent.PRIMARY, 0, 1);
        root.pointerUp(5, 5, PointerEvent.PRIMARY, 0);
        assertEquals(0, beneath[0]);
        click(root, confirm);
        assertEquals(1, inside[0]);

        // Tab stays inside the modal.
        root.keyPress(KeyPress.of(KeyPress.KEY_TAB));
        assertSame(confirm, root.focused());

        dialog.close();
        assertSame(underneath, root.focused());
        for (int i = 0; i < 60; i++) frame(root);
        assertTrue(root.overlays().isEmpty());
        assertFalse(confirm.isAttached());
    }

    @Test
    void lightDismissConsumesTheClickOutside() {
        int[] clicks = {0};
        Button target = button("Target").onClick(() -> clicks[0]++);
        Flex content = column(target).padding(20);
        UiRoot root = UiRoot.headless(content);
        frame(root);
        frame(root);
        Overlay popover = root.show(column(text("Menu")).padding(6), OverlayPlacement.at(200, 150)).dismissOnOutsideClick();
        frame(root);
        frame(root);
        click(root, target);
        assertFalse(popover.isOpen());
        assertEquals(0, clicks[0]);
        click(root, target);
        assertEquals(1, clicks[0]);
    }

    @Test
    void escapeClosesTheTopOverlayBeforeReachingTheHost() {
        UiRoot root = UiRoot.headless(column(text("Body")));
        frame(root);
        Overlay first = root.show(text("First"), OverlayPlacement.centered());
        Overlay second = root.show(text("Second"), OverlayPlacement.centered());
        assertTrue(root.keyPress(KeyPress.of(KeyPress.KEY_ESCAPE)));
        assertFalse(second.isOpen());
        assertTrue(first.isOpen());
        assertTrue(root.keyPress(KeyPress.of(KeyPress.KEY_ESCAPE)));
        assertFalse(root.keyPress(KeyPress.of(KeyPress.KEY_ESCAPE)));
    }

    @Test
    void watchesRunOncePerFrameAndStopAfterDetach() {
        State<Integer> players = State.of(1);
        int[] deliveries = {0};
        var label = text("").watch(players, value -> deliveries[0]++);
        Flex content = column(label);
        UiRoot root = UiRoot.headless(content);
        int initial = deliveries[0];
        players.set(2);
        players.set(3);
        frame(root);
        assertEquals(initial + 1, deliveries[0]);

        content.remove(label);
        players.set(4);
        frame(root);
        assertEquals(initial + 1, deliveries[0]);
        assertFalse(label.isAttached());
    }

    @Test
    void liveTextOfTheSameWidthRepaintsWithoutLayout() {
        int[] value = {10};
        var reading = text(() -> value[0] + " ms").singleLine();
        UiRoot root = UiRoot.headless(column(reading));
        frame(root);
        float width = reading.width();
        value[0] = 42;
        frame(root);
        assertEquals("42 ms", reading.text());
        assertEquals(width, reading.width());
    }

    @Test
    void hoverAppliesToTheHitElementAndItsAncestors() {
        Button inner = button("Inner");
        Flex card = column(inner).padding(10);
        UiRoot root = UiRoot.headless(column(card).padding(10));
        frame(root);
        frame(root);
        root.pointerMove(centerX(root, inner), centerY(root, inner));
        frame(root);
        assertTrue(inner.isHovered());
        assertTrue(card.isHovered());
        root.pointerLeave();
        frame(root);
        assertFalse(inner.isHovered());
        assertFalse(card.isHovered());
    }
}
