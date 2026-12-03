package dev.wiktorfila.filamcui.screen;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.components.Container;
import dev.wiktorfila.filamcui.components.Navigator;
import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.internal.MinecraftPlatform;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.StackLayout;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Themes;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.UiRoot;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A Minecraft screen built from FilaMCUI elements.
 *
 * <pre>{@code
 * public final class SettingsScreen extends UiScreen {
 *     public SettingsScreen(Screen parent) {
 *         super(Component.literal("Settings"), parent);
 *     }
 *
 *     protected Element<?> build() {
 *         return panel(heading("Settings"), ...).width(320).anchor(Anchor.CENTER);
 *     }
 * }
 * minecraft.gui.setScreen(new SettingsScreen(minecraft.gui.screen()));
 * }</pre>
 *
 * <h2>Lifecycle</h2>
 * <ul>
 *   <li>{@link #build()} runs once, the first time the screen opens. The element tree then lives as long as the
 *   screen object. Resizing the window or changing the GUI scale lays it out again without rebuilding it.</li>
 *   <li>Opening another screen on top, such as vanilla options, detaches the tree; returning attaches it again
 *   with its state intact.</li>
 *   <li>Closing, by Escape or {@link #close()}, plays the exit animation and then returns to the parent screen,
 *   or to the game when there is none.</li>
 * </ul>
 *
 * <h2>Background</h2>
 * On the title screen the panorama shows behind the interface; in game the world does. Either way it is dimmed
 * with the theme's backdrop color, which {@link #setBackgroundDim(boolean)} turns off.
 *
 * <h2>Input</h2>
 * Input goes to the elements first. What they do not consume goes to vanilla handling, so widgets that other
 * mods add to every screen keep working. Escape goes back in the {@link #setNavigator navigator} first, then
 * closes the screen. While a text field is focused, game key bindings are suspended.
 */
public abstract class UiScreen extends Screen {
    private static final double DOUBLE_CLICK_SECONDS = 0.25;
    private static final float DOUBLE_CLICK_DISTANCE = 4;

    private final @Nullable Screen parent;
    private Theme theme = Themes.defaultTheme();
    private boolean pausesGame = true;
    private boolean backgroundDim = true;
    private boolean animated = true;
    private Element<?> content;
    private ScreenFrame frame;
    private UiRoot root;
    private Navigator navigator;
    private final AnimatedFloat presence = new AnimatedFloat(0, MotionSpec.INSTANT);
    private boolean started;
    private boolean closing;
    private boolean leaving;

    // Double-click detection happens here rather than in Minecraft's mouse handler, which would otherwise keep a
    // reference to this screen until the next click anywhere. See mouseClicked.
    private double lastClickTime = -10;
    private float lastClickX;
    private float lastClickY;
    private int lastClickButton = -1;
    private int clickCount;

    protected UiScreen(Component title) {
        this(title, null);
    }

    protected UiScreen(Component title, @Nullable Screen parent) {
        super(title);
        this.parent = parent;
    }

    /** A screen whose content comes from a function, for screens too small for their own class. */
    public static UiScreen create(Component title, @Nullable Screen parent, Function<UiScreen, Element<?>> builder) {
        Objects.requireNonNull(builder);
        return new UiScreen(title, parent) {
            @Override
            protected Element<?> build() {
                return builder.apply(this);
            }
        };
    }

    /** Builds the interface. Called once, the first time the screen opens. */
    protected abstract Element<?> build();

    // Configuration. Call these in the constructor.

    public UiScreen setTheme(Theme value) {
        theme = Objects.requireNonNull(value);
        if (root != null) root.setTheme(value);
        return this;
    }

    /** Whether the game pauses in singleplayer while this screen is open. True by default, as for vanilla menus. */
    public UiScreen setPausesGame(boolean value) {
        pausesGame = value;
        return this;
    }

    /** Whether the panorama or world behind the screen is dimmed. */
    public UiScreen setBackgroundDim(boolean value) {
        backgroundDim = value;
        return this;
    }

    /** Whether the screen fades and rises in and out. Reduced motion turns this off regardless. */
    public UiScreen setAnimated(boolean value) {
        animated = value;
        return this;
    }

    /** A navigator that Escape and the mouse back button step back through before closing the screen. */
    public UiScreen setNavigator(Navigator value) {
        navigator = value;
        return this;
    }

    public Theme theme() {
        return theme;
    }

    /** The interface root while the screen is shown; null before it opens and while another screen is on top. */
    public @Nullable UiRoot ui() {
        return root;
    }

    public @Nullable Screen parent() {
        return parent;
    }

    // Vanilla lifecycle

    @Override
    protected void init() {
        if (content == null) {
            content = Objects.requireNonNull(build(), "build() returned null");
            frame = new ScreenFrame(content);
        }
        ensureRoot();
    }

    /** Layout follows the new size automatically, so nothing is rebuilt. */
    @Override
    protected void repositionElements() {
    }

    @Override
    public void added() {
        super.added();
        if (content != null) ensureRoot();
    }

    private void ensureRoot() {
        if (root != null) return;
        root = new UiRoot(frame, theme, new MinecraftPlatform(this));
    }

    @Override
    public void removed() {
        if (root != null) {
            root.dispose();
            root = null;
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return pausesGame;
    }

    @Override
    public boolean isInputCaptured() {
        return root != null && root.isEditingText() || super.isInputCaptured();
    }

    // Rendering

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) extractPanorama(graphics, delta);
        if (!backgroundDim) return;
        // Sampled with the clock of the previous frame: the background is extracted before the interface.
        float shown = started && root != null ? Math.clamp(presence.value(root.now(), reducedMotion()), 0, 1) : 0;
        int top = theme.colors().backdrop();
        int alpha = Math.round((top >>> 24) * shown);
        if (alpha <= 0) return;
        int dimTop = Math.round(alpha * 0.82f) << 24 | (top & 0xFFFFFF);
        int dimBottom = alpha << 24 | (top & 0xFFFFFF);
        new Canvas(graphics).surface(new Rect(0, 0, width, height), Corners.uniform(0),
            new Material(new Material.Gradient(dimTop, dimBottom, 90), 1, 0, 0, Material.Border.NONE, Material.Shadow.NONE, 0));
    }

    private boolean reducedMotion() {
        return root == null || root.reducedMotion() || !animated;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (root == null) return;
        var window = minecraft.getWindow();
        boolean active = minecraft.isWindowActive();
        // Poll the pointer every frame so hover follows content that moves under a still cursor.
        if (active) {
            root.pointerMove((float) minecraft.mouseHandler.getScaledXPos(window), (float) minecraft.mouseHandler.getScaledYPos(window));
        }
        root.frame(new Canvas(graphics), width, height, System.nanoTime(), active);
        if (!started) {
            started = true;
            presence.setSpec(theme.motion().enter());
            presence.snapTo(0);
            presence.animateTo(1, root.now(), reducedMotion());
        }
        float shown = Math.clamp(presence.value(root.now(), reducedMotion()), 0, 1);
        frame.setPresence(shown, theme.motion().travel());
        if (closing && shown <= 0.001f && !presence.isAnimating()) finishClosing();
        graphics.requestCursor(MinecraftPlatform.cursor(root.cursor()));
        // Widgets that other mods add to every screen still render, above the interface.
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    // Closing

    @Override
    public void onClose() {
        close();
    }

    /** Closes with the exit animation and returns to the parent screen. */
    public void close() {
        if (closing) {
            finishClosing();
            return;
        }
        closing = true;
        if (root == null || reducedMotion()) {
            finishClosing();
            return;
        }
        presence.setSpec(theme.motion().fade());
        presence.animateTo(0, root.now(), false);
    }

    private void finishClosing() {
        if (leaving) return;
        leaving = true;
        // Changing screens during extraction would replace this screen mid-frame. Defer to the client queue.
        minecraft.schedule(() -> {
            if (minecraft.gui.screen() == this) minecraft.gui.setScreen(parent);
        });
    }

    // Input. Elements first; what they leave goes to vanilla handling.

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (root == null || closing) return true;
        float x = (float) event.x();
        float y = (float) event.y();
        double now = root.now();
        boolean repeat = now - lastClickTime < DOUBLE_CLICK_SECONDS && event.button() == lastClickButton
            && Math.abs(x - lastClickX) < DOUBLE_CLICK_DISTANCE && Math.abs(y - lastClickY) < DOUBLE_CLICK_DISTANCE;
        clickCount = repeat ? clickCount + 1 : 1;
        lastClickTime = now;
        lastClickX = x;
        lastClickY = y;
        lastClickButton = event.button();
        if (event.button() == PointerEvent.BACK && navigator != null && navigator.back()) return false;
        if (root.pointerDown(x, y, event.button(), event.modifiers(), clickCount)) {
            // Consumed. Report it as unconsumed anyway: Minecraft's mouse handler remembers the screen of the
            // last consumed click for its own double-click detection, which would keep this screen and its
            // whole element tree reachable after it closes, until the next click. Nothing else handles an
            // unconsumed click while a screen is open, so this has no other effect.
            return false;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (root != null && root.pointerUp((float) event.x(), (float) event.y(), event.button(), event.modifiers())) return true;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (root != null && root.captured() != null) {
            root.pointerMove((float) event.x(), (float) event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (root != null) root.pointerMove((float) x, (float) y);
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (root != null && !closing && root.scroll((float) x, (float) y, scrollX, scrollY, 0)) return true;
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (root == null || closing) return event.isEscape() || super.keyPressed(event);
        KeyPress key = MinecraftPlatform.keyPress(event, false);
        if (root.keyPress(key)) return true;
        if (key.isEscape() && navigator != null && navigator.back()) return true;
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (root != null && !closing && root.character(event.codepoint())) return true;
        return super.charTyped(event);
    }

    // Narration

    @Override
    protected void updateNarrationState(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getNarrationMessage());
        String focused = root != null ? root.focusedNarration() : "";
        if (!focused.isEmpty()) output.add(NarratedElementType.HINT, Component.literal(focused));
    }

    /**
     * The root element of every screen: the developer's content, faded and lifted by the screen's open and close
     * animation. It fills the screen; content inside positions itself, typically centred.
     */
    private static final class ScreenFrame extends Container<ScreenFrame> {
        private final StackLayout layout = new StackLayout();

        ScreenFrame(Element<?> content) {
            layout.setHorizontal(Align.STRETCH);
            layout.setVertical(Align.STRETCH);
            add(content);
        }

        void setPresence(float shown, float travel) {
            opacity(shown).translate(0, (1 - shown) * travel);
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return layout.measure(children(), constraints);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            layout.arrange(children(), x, y, width, height);
        }
    }
}
