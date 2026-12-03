package dev.wiktorfila.filamcui.style;

/**
 * Corner radii and line widths of a theme, in GUI units.
 *
 * <ul>
 *   <li>{@code small}: key caps, badges, small marks.</li>
 *   <li>{@code medium}: cards, wells, inputs and plots.</li>
 *   <li>{@code large}: popovers, dialogs and menus.</li>
 *   <li>{@code panel}: the outer edge of a screen-sized panel.</li>
 *   <li>{@code controlsRounded}: true for pill-shaped buttons, switches and segments; false to give them the
 *   {@code medium} radius, for squarer themes.</li>
 *   <li>{@code line}: the width of hairlines and control borders. FilaScope uses half a unit, which is one device
 *   pixel at GUI scale 2.</li>
 * </ul>
 */
public record Shape(float small, float medium, float large, float panel, boolean controlsRounded, float line) {
    public static final Shape SOFT = new Shape(3, 6, 8, 18, true, 0.5f);
    public static final Shape CRISP = new Shape(1.5f, 3, 4, 6, false, 0.5f);
    public static final Shape SQUARE = new Shape(0, 0, 0, 0, false, 1);

    public Shape {
        if (!(small >= 0 && medium >= 0 && large >= 0 && panel >= 0 && line > 0)) throw new IllegalArgumentException("Invalid shape");
    }

    /** The radius for buttons, switches and segments of the given height. */
    public float control(float height) {
        return controlsRounded ? height / 2 : medium;
    }
}
