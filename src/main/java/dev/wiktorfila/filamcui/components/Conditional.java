package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Content shown while a condition holds, fading in and out with the theme's fade motion. The content is built the
 * first time the condition is true and kept afterwards, so its state survives being hidden.
 *
 * <pre>{@code
 * Ui.when(advanced, () -> column(...advanced settings...))
 * }</pre>
 *
 * <p>While hidden it takes no space. For content that should keep its space, use {@code invisible(true)} instead.
 */
public final class Conditional extends Element<Conditional> {
    private final Supplier<? extends Element<?>> builder;
    private final AnimatedFloat presence = new AnimatedFloat(0, MotionSpec.INSTANT);
    private Element<?> content;
    private boolean condition;
    private boolean firstValue = true;

    public Conditional(Observable<Boolean> condition, Supplier<? extends Element<?>> builder) {
        this.builder = Objects.requireNonNull(builder);
        watch(condition, this::conditionChanged);
        setWantsFrames(true);
    }

    private void conditionChanged(Boolean value) {
        condition = Boolean.TRUE.equals(value);
        if (condition && content == null) {
            content = Objects.requireNonNull(builder.get());
            addChild(content);
        }
        if (firstValue || root() == null) {
            presence.snapTo(condition ? 1 : 0);
            firstValue = false;
        } else {
            presence.setSpec(effectiveTheme().motion().fade());
            presence.animateTo(condition ? 1 : 0, root());
        }
        visible(condition || presence.isAnimating());
        markLayoutDirty();
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (root() == null) return;
        float shown = Math.clamp(presence.value(root()), 0, 1);
        opacity(shown);
        // Once fully faded out, take no space.
        if (!condition && !presence.isAnimating()) visible(false);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        if (content == null) return Size.ZERO;
        return content.measure(constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        if (content != null) content.place(x, y, width, height);
    }
}
