package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;

/**
 * A placeholder shape shown while content loads, with a soft highlight drifting across it. Give it the size of
 * the content it stands in for, so nothing jumps when the content arrives. Under reduced motion the highlight
 * stays still.
 */
public final class Skeleton extends Element<Skeleton> {
    private final float naturalWidth;
    private final float naturalHeight;

    public Skeleton(float width, float height) {
        this.naturalWidth = width;
        this.naturalHeight = height;
        pointerTransparent(true);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.SKELETON;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(naturalWidth, naturalHeight);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Rect bounds = context.bounds();
        if (bounds.empty()) return;
        // The highlight is a wide horizontal gradient band crossing every 1.6 seconds.
        float cycle = context.reducedMotion() ? 0.5f : (float) ((context.now() % 1.6) / 1.6);
        float band = Math.max(24, bounds.width() * 0.6f);
        float x = bounds.x() - band + cycle * (bounds.width() + band * 2);
        int light = Colors.withAlpha(context.theme().dark() ? 0xFFFFFFFF : 0xFF000000, 0.06f);
        try (var clip = context.clip(bounds)) {
            Material left = new Material(new Material.Gradient(0, light, 0), 1, 0, 0, Material.Border.NONE, Material.Shadow.NONE, 0);
            Material right = new Material(new Material.Gradient(light, 0, 0), 1, 0, 0, Material.Border.NONE, Material.Shadow.NONE, 0);
            var corners = mainStyle().corners(bounds.width(), bounds.height(), context);
            context.surface(new Rect(x, bounds.y(), band / 2, bounds.height()), corners, left);
            context.surface(new Rect(x + band / 2, bounds.y(), band / 2, bounds.height()), corners, right);
        }
    }
}
