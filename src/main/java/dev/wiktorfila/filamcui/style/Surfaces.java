package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.render.Material;
import java.util.Objects;

/**
 * How a theme's surfaces are made: whether panels are frosted glass, and how much grain, key light and shadow
 * they carry.
 *
 * <ul>
 *   <li>{@code treatment}: {@link Treatment#FROSTED} panels blur the world behind them; {@link Treatment#CLEAR}
 *   panels are tinted glass without blur, cheaper and steadier over busy scenes; {@link Treatment#SOLID} panels
 *   are opaque.</li>
 *   <li>{@code frost}: how much blurred scene shows through frosted panels, 0 to 1.</li>
 *   <li>{@code grain}: film grain on panels, 0 to 1. A little grain hides banding in dark gradients.</li>
 *   <li>{@code panelLight} and {@code controlLight}: the key light that brightens upper rims, 0 to 1.</li>
 *   <li>{@code low}, {@code medium} and {@code high}: shadows for raised marks, floating overlays and panels.</li>
 * </ul>
 *
 * <p>Only panels use frost. Controls, popovers and the HUD never sample the backdrop: a frosted surface over a
 * frosted panel would show the world rather than the panel, and the HUD must stay inexpensive.
 */
public record Surfaces(Treatment treatment, float frost, float grain, float panelLight, float controlLight,
                       Material.Shadow low, Material.Shadow medium, Material.Shadow high) {
    public enum Treatment { FROSTED, CLEAR, SOLID }

    public Surfaces {
        Objects.requireNonNull(treatment);
        Objects.requireNonNull(low);
        Objects.requireNonNull(medium);
        Objects.requireNonNull(high);
        for (float value : new float[]{frost, grain, panelLight, controlLight}) {
            if (!(value >= 0 && value <= 1)) throw new IllegalArgumentException("Surface amounts must be in [0, 1]");
        }
    }

    /** FilaScope's frosted glass. */
    public static final Surfaces GLASS = new Surfaces(Treatment.FROSTED, 0.92f, 0.22f, 0.85f, 0.6f,
        new Material.Shadow(5, 0, 1.5f, 0x40000000),
        new Material.Shadow(10, 0, 4, 0x80000000),
        new Material.Shadow(26, 0, 12, 0x8C02040A));

    public Surfaces withTreatment(Treatment next) {
        return new Surfaces(next, frost, grain, panelLight, controlLight, low, medium, high);
    }
}
