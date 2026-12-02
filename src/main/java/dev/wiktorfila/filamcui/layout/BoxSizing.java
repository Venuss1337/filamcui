package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;

/**
 * The rules every element applies to its own box before laying out its content.
 *
 * <p>Measuring an element happens in three steps:
 * <ol>
 *   <li>{@link #ownConstraints} narrows what the parent offers with the element's own width, height, minimum,
 *   maximum and aspect ratio. The parent's constraints always win: an element never reports a size outside them.
 *   Between the element's own settings, the minimum wins over the maximum, as in CSS.</li>
 *   <li>The element measures its content inside those constraints minus its padding.</li>
 *   <li>{@link #finish} adds the padding back and clamps the result to the element's constraints.</li>
 * </ol>
 */
public final class BoxSizing {
    private BoxSizing() {}

    public static Constraints ownConstraints(LayoutProperties properties, Constraints offered) {
        float minWidth = resolveMinimum(properties.minWidth(), offered.maxWidth());
        float maxWidth = resolveMaximum(properties.maxWidth(), offered.maxWidth());
        float minHeight = resolveMinimum(properties.minHeight(), offered.maxHeight());
        float maxHeight = resolveMaximum(properties.maxHeight(), offered.maxHeight());
        maxWidth = Math.max(maxWidth, minWidth);
        maxHeight = Math.max(maxHeight, minHeight);

        // Intersect the element's own range with the offered range. The offered range wins when they disagree.
        float lowWidth = Math.clamp(minWidth, offered.minWidth(), offered.maxWidth());
        float highWidth = Math.clamp(maxWidth, lowWidth, offered.maxWidth());
        float lowHeight = Math.clamp(minHeight, offered.minHeight(), offered.maxHeight());
        float highHeight = Math.clamp(maxHeight, lowHeight, offered.maxHeight());

        float width = properties.width().resolve(offered.maxWidth());
        if (!Float.isNaN(width)) {
            width = Math.clamp(width, lowWidth, highWidth);
            lowWidth = highWidth = width;
        }
        float height = properties.height().resolve(offered.maxHeight());
        if (!Float.isNaN(height)) {
            height = Math.clamp(height, lowHeight, highHeight);
            lowHeight = highHeight = height;
        }

        // An aspect ratio derives the free dimension from the fixed one. Width takes priority when both are free
        // but bounded, because interfaces usually constrain width and let height follow.
        float ratio = properties.aspectRatio();
        if (!Float.isNaN(ratio)) {
            boolean widthFixed = lowWidth == highWidth;
            boolean heightFixed = lowHeight == highHeight;
            if (widthFixed && !heightFixed) {
                float derived = Math.clamp(lowWidth / ratio, lowHeight, highHeight);
                lowHeight = highHeight = derived;
            } else if (heightFixed && !widthFixed) {
                float derived = Math.clamp(lowHeight * ratio, lowWidth, highWidth);
                lowWidth = highWidth = derived;
            }
        }
        return new Constraints(lowWidth, highWidth, lowHeight, highHeight);
    }

    /** The constraints for the content box: the element's constraints minus padding. */
    public static Constraints contentConstraints(Constraints own, Insets padding) {
        return own.deflate(padding);
    }

    /**
     * The final border-box size from the measured content size. Applies the aspect ratio when neither dimension
     * was fixed, using the measured width.
     */
    public static Size finish(LayoutProperties properties, Constraints own, Size content) {
        Insets padding = properties.padding();
        float width = own.clampWidth(content.width() + padding.horizontal());
        float height = own.clampHeight(content.height() + padding.vertical());
        float ratio = properties.aspectRatio();
        if (!Float.isNaN(ratio) && !own.hasTightWidth() && !own.hasTightHeight()) {
            height = own.clampHeight(width / ratio);
        }
        return new Size(width, height);
    }

    private static float resolveMinimum(Length length, float basis) {
        float value = length.resolve(basis);
        return Float.isNaN(value) ? 0 : value;
    }

    private static float resolveMaximum(Length length, float basis) {
        float value = length.resolve(basis);
        return Float.isNaN(value) ? Constraints.INFINITE : value;
    }
}
