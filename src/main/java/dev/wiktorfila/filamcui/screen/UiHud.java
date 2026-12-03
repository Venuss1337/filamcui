package dev.wiktorfila.filamcui.screen;

import dev.wiktorfila.filamcui.components.Container;
import dev.wiktorfila.filamcui.internal.MinecraftPlatform;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.StackLayout;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Themes;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.UiRoot;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * An in-game overlay built from elements: a status panel, a minimap frame, live readings.
 *
 * <pre>{@code
 * UiHud.register(Identifier.fromNamespaceAndPath("yourmod", "status"), () ->
 *         panel(text(() -> fps() + " FPS")).styleSlot(Slots.HUD).anchor(Anchor.TOP_LEFT).margin(8))
 *     .visibleWhen(config::showHud);
 * }</pre>
 *
 * <h2>Behavior</h2>
 * <ul>
 *   <li>The content fills the screen; position it with {@code anchor}, {@code left} and {@code top}.</li>
 *   <li>It is built on first display and kept. While {@link #visibleWhen} is false nothing runs: no layout, no
 *   painting, no clock.</li>
 *   <li>A HUD does not take input. It draws under screens, and is hidden with the rest of the HUD by F1.</li>
 *   <li>Keep HUDs free of frosted glass: frost adds a pass over the whole screen every frame. The theme's
 *   {@code Slots.HUD} style is clear glass for this reason.</li>
 * </ul>
 */
public final class UiHud {
    private final Supplier<? extends Element<?>> builder;
    private Theme theme = Themes.defaultTheme();
    private BooleanSupplier visible = () -> true;
    private UiRoot root;

    private UiHud(Supplier<? extends Element<?>> builder) {
        this.builder = builder;
    }

    /** Registers a HUD drawn just below the chat. Call once, in your client initializer. */
    public static UiHud register(Identifier id, Supplier<? extends Element<?>> content) {
        Objects.requireNonNull(id);
        UiHud hud = new UiHud(Objects.requireNonNull(content));
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, hud::extract);
        return hud;
    }

    public UiHud theme(Theme value) {
        theme = Objects.requireNonNull(value);
        if (root != null) root.setTheme(value);
        return this;
    }

    /** Shows the HUD only while the condition holds, checked each frame. */
    public UiHud visibleWhen(BooleanSupplier condition) {
        visible = Objects.requireNonNull(condition);
        return this;
    }

    private void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!visible.getAsBoolean()) return;
        if (root == null) root = new UiRoot(new HudFrame(builder.get()), theme, new MinecraftPlatform(null));
        Minecraft minecraft = Minecraft.getInstance();
        root.frame(new Canvas(graphics), graphics.guiWidth(), graphics.guiHeight(), System.nanoTime(), minecraft.isWindowActive());
    }

    /** Fills the screen so the content can anchor itself to edges and corners. */
    private static final class HudFrame extends Container<HudFrame> {
        private final StackLayout layout = new StackLayout();

        HudFrame(Element<?> content) {
            layout.setHorizontal(Align.START);
            layout.setVertical(Align.START);
            add(content);
            pointerTransparent(true);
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
