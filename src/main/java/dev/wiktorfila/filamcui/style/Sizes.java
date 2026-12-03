package dev.wiktorfila.filamcui.style;

/**
 * Default control dimensions of a theme, in GUI units. Components use them unless an instance sets a size, so a
 * theme can make every control larger for touch-like, comfortable interfaces or smaller for dense tools.
 */
public record Sizes(
    float controlSmall,
    float controlMedium,
    float controlLarge,
    float switchWidth,
    float switchHeight,
    float checkbox,
    float sliderTrack,
    float sliderThumb,
    float icon
) {
    /** FilaScope's dimensions. */
    public static final Sizes DEFAULT = new Sizes(12, 16, 20, 20, 11, 9, 3, 9, 7);
    /** Larger targets: about a quarter bigger. */
    public static final Sizes COMFORTABLE = new Sizes(15, 20, 24, 24, 13, 11, 4, 11, 8.5f);
    /** Minecraft's own proportions: 20-unit buttons, like vanilla. */
    public static final Sizes VANILLA = new Sizes(16, 20, 24, 22, 12, 10, 4, 10, 8);

    /** The control height for a size. */
    public float control(ControlSize size) {
        return switch (size) {
            case SMALL -> controlSmall;
            case MEDIUM -> controlMedium;
            case LARGE -> controlLarge;
        };
    }
}
