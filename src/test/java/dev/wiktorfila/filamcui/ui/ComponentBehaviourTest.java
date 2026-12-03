package dev.wiktorfila.filamcui.ui;

import static dev.wiktorfila.filamcui.components.Ui.button;
import static dev.wiktorfila.filamcui.components.Ui.column;
import static dev.wiktorfila.filamcui.components.Ui.list;
import static dev.wiktorfila.filamcui.components.Ui.scroll;
import static dev.wiktorfila.filamcui.components.Ui.text;
import static dev.wiktorfila.filamcui.components.Ui.textField;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wiktorfila.filamcui.animation.Animation;
import dev.wiktorfila.filamcui.animation.Easing;
import dev.wiktorfila.filamcui.components.Button;
import dev.wiktorfila.filamcui.components.Dialog;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.ListView;
import dev.wiktorfila.filamcui.components.Navigator;
import dev.wiktorfila.filamcui.components.ScrollView;
import dev.wiktorfila.filamcui.components.TextField;
import dev.wiktorfila.filamcui.internal.TextLayout;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.Themes;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Behaviour of components and element lifecycles inside a headless root. */
class ComponentBehaviourTest {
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

    private void frames(UiRoot root, int count) {
        for (int i = 0; i < count; i++) frame(root);
    }

    /** A root that settles animations immediately, so tests see final states after one frame. */
    private UiRoot settledRoot(Element<?> content) {
        UiRoot root = UiRoot.headless(content);
        root.setReducedMotion(true);
        frame(root);
        return root;
    }

    @Test
    void listsBuildOnlyTheRowsInViewAndBuildMoreWhileScrolling() {
        AtomicInteger built = new AtomicInteger();
        List<Integer> items = IntStream.range(0, 10_000).boxed().toList();
        ListView<Integer> view = list(items, item -> {
            built.incrementAndGet();
            return text("Row " + item);
        }).rowHeight(20);
        view.height(100);
        UiRoot root = settledRoot(column(view));

        int initial = built.get();
        assertTrue(initial > 0 && initial < 20, "built " + initial + " rows for a 5-row viewport");

        var bounds = root.screenBounds(view);
        root.scroll(bounds.x() + 10, bounds.y() + 10, 0, -20, 0);
        frames(root, 30);
        int afterScroll = built.get();
        assertTrue(afterScroll > initial, "scrolling builds the rows that come into view");
        assertTrue(afterScroll < 200, "scrolling never builds the whole list, built " + afterScroll);
    }

    @Test
    void scrollViewsClampTheirOffsetAndHitTestTheScrolledContent() {
        Flex content = column().gap(0);
        Button first = button("First");
        content.add(first);
        for (int i = 0; i < 40; i++) content.add(text("Line " + i).height(10));
        ScrollView view = scroll(content);
        view.height(60);
        UiRoot root = settledRoot(column(view));

        assertTrue(view.maxOffset() > 0);
        view.scrollTo(100_000, false);
        frame(root);
        assertEquals(view.maxOffset(), view.offset(), 0.01f);

        var viewBounds = root.screenBounds(view);
        Element<?> hit = root.hitTest(viewBounds.x() + 5, viewBounds.y() + 2);
        assertFalse(hit == first || hit != null && hit.isDescendantOf(first), "the first button is scrolled out of view");

        view.scrollTo(0, false);
        frame(root);
        hit = root.hitTest(viewBounds.x() + 5, viewBounds.y() + 2);
        assertTrue(hit == first || hit != null && hit.isDescendantOf(first));
    }

    @Test
    void navigatorsKeepPagesBeneathAliveAndDiscardPoppedOnes() {
        Element<?> home = text("Home");
        Navigator navigator = new Navigator(Navigator.Page.of("Home", home));
        UiRoot root = settledRoot(column(navigator.grow(1)));
        assertFalse(navigator.canGoBack());

        AtomicInteger detailsBuilt = new AtomicInteger();
        navigator.push(Navigator.Page.of("Details", () -> {
            detailsBuilt.incrementAndGet();
            return text("Details");
        }));
        frames(root, 2);
        assertEquals("Details", navigator.current().title());
        assertTrue(navigator.canGoBack());
        assertEquals(1, detailsBuilt.get());

        assertTrue(navigator.back());
        frames(root, 2);
        assertEquals("Home", navigator.current().title());
        assertTrue(home.isAttached(), "the first page's own element comes back");
        assertFalse(navigator.back(), "back at the first page does nothing, so the screen can close");

        navigator.push(Navigator.Page.of("A", text("A")));
        navigator.push(Navigator.Page.of("B", text("B")));
        navigator.backTo(0);
        frames(root, 2);
        assertEquals(1, navigator.pages().size());
    }

    @Test
    void subscriptionsAndPlaybacksEndWhenAnElementLeavesAndReopenWhenItReturns() {
        State<String> name = State.of("Alex");
        AtomicInteger heard = new AtomicInteger();
        Element<?> label = text("Alex").subscribe(name, value -> heard.incrementAndGet());
        AtomicBoolean finished = new AtomicBoolean();
        label.play(Animation.tween(0, 1, 10, Easing.LINEAR), value -> {}).onComplete(() -> finished.set(true));
        Flex parent = column(label);
        UiRoot root = UiRoot.headless(parent);
        frame(root);
        assertEquals(1, name.subscriberCount());

        parent.remove(label);
        frame(root);
        assertEquals(0, name.subscriberCount(), "detaching closes the subscription");
        frames(root, 5);
        assertFalse(finished.get(), "a cancelled playback never completes");

        name.set("Steve");
        assertEquals(0, heard.get(), "a detached element hears nothing");

        parent.add(label);
        frame(root);
        assertEquals(1, name.subscriberCount(), "attaching again reopens it");
        name.set("Kai");
        assertEquals(1, heard.get());

        root.dispose();
        assertEquals(0, name.subscriberCount(), "disposing the root releases everything");
    }

    @Test
    void unconsumedKeysBubbleToAncestors() {
        Button target = button("Focused");
        AtomicInteger handled = new AtomicInteger();
        Flex parent = column(target).onKeyPress(key -> {
            if (key.key() != KeyPress.KEY_DELETE) return false;
            handled.incrementAndGet();
            return true;
        });
        UiRoot root = settledRoot(parent);
        root.focus(target, true);

        assertTrue(root.keyPress(KeyPress.of(KeyPress.KEY_DELETE)));
        assertEquals(1, handled.get());
        assertFalse(root.keyPress(KeyPress.of(KeyPress.KEY_HOME)), "keys nobody handles go back to the host");
    }

    @Test
    void typingIntoAFocusedTextFieldUpdatesItsBinding() {
        State<String> name = State.of("");
        TextField field = textField().bind(name);
        UiRoot root = settledRoot(column(field));
        var bounds = root.screenBounds(field);
        root.pointerDown(bounds.x() + 4, bounds.y() + bounds.height() / 2, PointerEvent.PRIMARY, 0, 1);
        root.pointerUp(bounds.x() + 4, bounds.y() + bounds.height() / 2, PointerEvent.PRIMARY, 0);
        assertSame(field, root.focused());
        assertTrue(root.isEditingText());

        "Steve".codePoints().forEach(root::character);
        root.keyPress(KeyPress.of(KeyPress.KEY_BACKSPACE));
        frame(root);
        assertEquals("Stev", name.get());
    }

    @Test
    void destructiveDialogsFocusCancelSoEnterNeverConfirms() {
        AtomicBoolean deleted = new AtomicBoolean();
        Button opener = button("Delete");
        UiRoot root = settledRoot(column(opener));
        root.focus(opener, true);
        Dialog.confirm("Delete world?", "This cannot be undone.", "Delete", () -> deleted.set(true)).danger().open(root);
        frames(root, 3);

        assertNotNull(root.focused());
        root.keyPress(KeyPress.of(KeyPress.KEY_RETURN));
        frames(root, 3);
        assertFalse(deleted.get());
        assertSame(opener, root.focused(), "focus returns to the element that opened the dialog");
    }

    @Test
    void aThemeOnASubtreeAppliesToEverythingInsideIt() {
        Element<?> inner = text("Inside");
        Flex card = column(inner).theme(Themes.PAPER);
        Element<?> outer = text("Outside");
        settledRoot(column(card, outer));
        assertSame(Themes.PAPER, inner.effectiveTheme());
        assertSame(Themes.defaultTheme(), outer.effectiveTheme());
    }
}
