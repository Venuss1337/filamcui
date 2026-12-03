package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.render.Canvas;

/**
 * FilaMCUI's built-in vector icons: thin, rounded strokes on a 16-unit grid that match Inter's weight at interface
 * sizes. They are drawn with the antialiased stroke and surface shaders, so they are crisp at every GUI scale and
 * cost no textures.
 *
 * <p>Each constant's artwork is a short list of {@link IconPen} calls; reading one is the quickest way to learn
 * how to add your own with {@link Icon#vector}.
 */
public enum Icons implements Icon {
    CHECK(pen -> pen.path(3.5f, 8.5f, 6.5f, 11.5f, 12.5f, 4.5f)),
    CLOSE(pen -> {
        pen.line(4, 4, 12, 12);
        pen.line(12, 4, 4, 12);
    }),
    PLUS(pen -> {
        pen.line(8, 3, 8, 13);
        pen.line(3, 8, 13, 8);
    }),
    MINUS(pen -> pen.line(3, 8, 13, 8)),
    CHEVRON_LEFT(pen -> pen.path(10, 3.5f, 5.5f, 8, 10, 12.5f)),
    CHEVRON_RIGHT(pen -> pen.path(6, 3.5f, 10.5f, 8, 6, 12.5f)),
    CHEVRON_UP(pen -> pen.path(3.5f, 10, 8, 5.5f, 12.5f, 10)),
    CHEVRON_DOWN(pen -> pen.path(3.5f, 6, 8, 10.5f, 12.5f, 6)),
    DOUBLE_CHEVRON_LEFT(pen -> {
        pen.path(8, 3.5f, 3.5f, 8, 8, 12.5f);
        pen.path(12.5f, 3.5f, 8, 8, 12.5f, 12.5f);
    }),
    DOUBLE_CHEVRON_RIGHT(pen -> {
        pen.path(3.5f, 3.5f, 8, 8, 3.5f, 12.5f);
        pen.path(8, 3.5f, 12.5f, 8, 8, 12.5f);
    }),
    ARROW_LEFT(pen -> {
        pen.line(13, 8, 3.5f, 8);
        pen.path(7.5f, 4, 3.5f, 8, 7.5f, 12);
    }),
    ARROW_RIGHT(pen -> {
        pen.line(3, 8, 12.5f, 8);
        pen.path(8.5f, 4, 12.5f, 8, 8.5f, 12);
    }),
    ARROW_UP(pen -> {
        pen.line(8, 13, 8, 3.5f);
        pen.path(4, 7.5f, 8, 3.5f, 12, 7.5f);
    }),
    ARROW_DOWN(pen -> {
        pen.line(8, 3, 8, 12.5f);
        pen.path(4, 8.5f, 8, 12.5f, 12, 8.5f);
    }),
    SEARCH(pen -> {
        pen.ring(7, 7, 4);
        pen.line(10, 10, 13.5f, 13.5f);
    }),
    MENU(pen -> {
        pen.line(3, 4.5f, 13, 4.5f);
        pen.line(3, 8, 13, 8);
        pen.line(3, 11.5f, 13, 11.5f);
    }),
    MORE(pen -> {
        pen.dot(3.5f, 8, 1.2f);
        pen.dot(8, 8, 1.2f);
        pen.dot(12.5f, 8, 1.2f);
    }),
    SETTINGS(pen -> {
        pen.ring(8, 8, 2.2f);
        // Eight teeth around a ring read as a gear without the cost of a complex outline.
        pen.ring(8, 8, 4.6f);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            pen.line(8 + cos * 4.6f, 8 + sin * 4.6f, 8 + cos * 6.4f, 8 + sin * 6.4f);
        }
    }),
    HOME(pen -> {
        pen.path(2.5f, 7.5f, 8, 3, 13.5f, 7.5f);
        pen.path(4.5f, 6.5f, 4.5f, 13, 11.5f, 13, 11.5f, 6.5f);
    }),
    INFO(pen -> {
        pen.ring(8, 8, 6);
        pen.line(8, 7.2f, 8, 11.2f);
        pen.dot(8, 5, 0.9f);
    }),
    WARNING(pen -> {
        pen.path(8, 2.5f, 14, 13, 2, 13, 8, 2.5f);
        pen.line(8, 6.5f, 8, 9.5f);
        pen.dot(8, 11.3f, 0.85f);
    }),
    ERROR(pen -> {
        pen.ring(8, 8, 6);
        pen.line(5.8f, 5.8f, 10.2f, 10.2f);
        pen.line(10.2f, 5.8f, 5.8f, 10.2f);
    }),
    SUCCESS(pen -> {
        pen.ring(8, 8, 6);
        pen.path(5.2f, 8.2f, 7.2f, 10.2f, 10.8f, 6.2f);
    }),
    PLAY(pen -> pen.triangle(4.5f, 3, 13, 13, 8)),
    PAUSE(pen -> {
        pen.box(4, 3, 2.6f, 10, 0.8f, true);
        pen.box(9.4f, 3, 2.6f, 10, 0.8f, true);
    }),
    STOP(pen -> pen.box(3.5f, 3.5f, 9, 9, 1.4f, true)),
    RECORD(pen -> pen.dot(8, 8, 4.5f)),
    REFRESH(pen -> {
        // An open circle drawn as an arc of points, with an arrow head at its end.
        float[] arc = new float[22];
        for (int i = 0; i <= 10; i++) {
            double angle = Math.toRadians(-60 + i * 30);
            arc[i * 2] = 8 + (float) Math.cos(angle) * 5;
            arc[i * 2 + 1] = 8 + (float) Math.sin(angle) * 5;
        }
        pen.path(arc);
        pen.path(12.4f, 1.6f, 10.5f, 3.67f, 13.2f, 4.9f);
    }),
    TRASH(pen -> {
        pen.line(2.5f, 4.5f, 13.5f, 4.5f);
        pen.path(6, 4.5f, 6, 2.8f, 10, 2.8f, 10, 4.5f);
        pen.path(4, 4.5f, 4.8f, 13.5f, 11.2f, 13.5f, 12, 4.5f);
    }),
    EDIT(pen -> {
        pen.path(3, 13, 3.5f, 10.2f, 10.8f, 2.9f, 13.1f, 5.2f, 5.8f, 12.5f, 3, 13);
        pen.line(9.3f, 4.4f, 11.6f, 6.7f);
    }),
    STAR(pen -> {
        float[] star = new float[22];
        for (int i = 0; i <= 10; i++) {
            double angle = Math.toRadians(-90 + i * 36);
            float radius = i % 2 == 0 ? 6 : 2.6f;
            star[i * 2] = 8 + (float) Math.cos(angle) * radius;
            star[i * 2 + 1] = 8.6f + (float) Math.sin(angle) * radius;
        }
        pen.path(star);
    }),
    USER(pen -> {
        pen.ring(8, 5.5f, 2.8f);
        pen.path(2.8f, 14, 3.4f, 11.2f, 5.6f, 9.6f, 10.4f, 9.6f, 12.6f, 11.2f, 13.2f, 14);
    }),
    GLOBE(pen -> {
        pen.ring(8, 8, 6);
        pen.line(2, 8, 14, 8);
        pen.path(8, 2, 5.6f, 5, 5, 8, 5.6f, 11, 8, 14);
        pen.path(8, 2, 10.4f, 5, 11, 8, 10.4f, 11, 8, 14);
    }),
    FOLDER(pen -> pen.path(2.5f, 4, 6.5f, 4, 8, 5.5f, 13.5f, 5.5f, 13.5f, 12.5f, 2.5f, 12.5f, 2.5f, 4)),
    EYE(pen -> {
        pen.path(1.5f, 8, 4, 5, 8, 3.6f, 12, 5, 14.5f, 8, 12, 11, 8, 12.4f, 4, 11, 1.5f, 8);
        pen.ring(8, 8, 2);
    }),
    LOCK(pen -> {
        pen.box(3.5f, 7, 9, 7, 1.5f, false);
        pen.path(5.5f, 7, 5.5f, 5, 6.5f, 3.2f, 8, 2.7f, 9.5f, 3.2f, 10.5f, 5, 10.5f, 7);
    }),
    CLOCK(pen -> {
        pen.ring(8, 8, 6);
        pen.path(8, 4.5f, 8, 8, 10.5f, 9.5f);
    }),
    CHART(pen -> {
        pen.path(2.5f, 2.5f, 2.5f, 13.5f, 13.5f, 13.5f);
        pen.path(4.5f, 10.5f, 7, 7.5f, 9.5f, 9, 13, 4.5f);
    }),
    LIST(pen -> {
        for (int row = 0; row < 3; row++) {
            float y = 4 + row * 4;
            pen.dot(3.5f, y, 1);
            pen.line(6.5f, y, 13.5f, y);
        }
    }),
    GRID(pen -> {
        pen.box(2.5f, 2.5f, 4.5f, 4.5f, 1, false);
        pen.box(9, 2.5f, 4.5f, 4.5f, 1, false);
        pen.box(2.5f, 9, 4.5f, 4.5f, 1, false);
        pen.box(9, 9, 4.5f, 4.5f, 1, false);
    }),
    SORT_ASCENDING(pen -> pen.path(4.5f, 10, 8, 6, 11.5f, 10)),
    SORT_DESCENDING(pen -> pen.path(4.5f, 6, 8, 10, 11.5f, 6)),
    EXTERNAL(pen -> {
        pen.path(7, 3.5f, 3.5f, 3.5f, 3.5f, 12.5f, 12.5f, 12.5f, 12.5f, 9);
        pen.line(8, 8, 13, 3);
        pen.path(9.5f, 3, 13, 3, 13, 6.5f);
    }),
    DOWNLOAD(pen -> {
        pen.line(8, 2.5f, 8, 10);
        pen.path(4.8f, 7, 8, 10.2f, 11.2f, 7);
        pen.path(3, 11, 3, 13.5f, 13, 13.5f, 13, 11);
    }),
    COPY(pen -> {
        pen.box(5.5f, 5.5f, 8, 8, 1.4f, false);
        pen.path(3.5f, 10.5f, 2.5f, 10.5f, 2.5f, 2.5f, 10.5f, 2.5f, 10.5f, 3.5f);
    }),
    FILTER(pen -> pen.path(2.5f, 3.5f, 13.5f, 3.5f, 9.2f, 8.6f, 9.2f, 13, 6.8f, 11.8f, 6.8f, 8.6f, 2.5f, 3.5f)),
    BELL(pen -> {
        pen.path(3.5f, 11.5f, 4.5f, 10, 4.5f, 6.5f, 5.6f, 4, 8, 3, 10.4f, 4, 11.5f, 6.5f, 11.5f, 10, 12.5f, 11.5f, 3.5f, 11.5f);
        pen.path(6.6f, 13.2f, 8, 14, 9.4f, 13.2f);
    }),
    SUN(pen -> {
        pen.ring(8, 8, 2.8f);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            pen.line(8 + cos * 4.8f, 8 + sin * 4.8f, 8 + cos * 6.3f, 8 + sin * 6.3f);
        }
    }),
    MOON(pen -> pen.path(10.5f, 2.6f, 7.6f, 3.6f, 5.8f, 6.2f, 5.8f, 9.4f, 7.6f, 12, 10.5f, 13, 13.4f, 12, 11.3f, 11.6f,
        9.5f, 10, 8.6f, 8, 9, 5.6f, 10.5f, 2.6f)),
    PALETTE(pen -> {
        pen.path(8, 2.5f, 4, 3.8f, 2.5f, 7.5f, 3.6f, 11.3f, 7, 13.5f, 9, 13, 9, 11.2f, 10.6f, 10.4f, 12.8f, 10.4f,
            13.5f, 8, 12.4f, 4.6f, 8, 2.5f);
        pen.dot(5.6f, 6.6f, 0.9f);
        pen.dot(8.4f, 5.2f, 0.9f);
        pen.dot(11, 7, 0.9f);
    }),
    CUBE(pen -> {
        pen.path(8, 2, 13.5f, 5, 13.5f, 11, 8, 14, 2.5f, 11, 2.5f, 5, 8, 2);
        pen.path(2.5f, 5, 8, 8, 13.5f, 5);
        pen.line(8, 8, 8, 14);
    }),
    PICKAXE(pen -> {
        pen.path(2.8f, 5.4f, 6.4f, 2.8f, 10.4f, 2.6f, 13.4f, 5.6f, 13.2f, 9.6f, 10.6f, 13.2f);
        pen.line(4.2f, 13.6f, 10.4f, 7.4f);
    }),
    SERVER(pen -> {
        pen.box(2.5f, 2.5f, 11, 4.6f, 1.2f, false);
        pen.box(2.5f, 8.9f, 11, 4.6f, 1.2f, false);
        pen.dot(5, 4.8f, 0.8f);
        pen.dot(5, 11.2f, 0.8f);
    }),
    KEYBOARD(pen -> {
        pen.box(1.5f, 4, 13, 8.5f, 1.4f, false);
        pen.dot(4.4f, 7, 0.6f);
        pen.dot(6.8f, 7, 0.6f);
        pen.dot(9.2f, 7, 0.6f);
        pen.dot(11.6f, 7, 0.6f);
        pen.line(5, 9.8f, 11, 9.8f);
    }),
    LINK(pen -> {
        pen.path(7, 9, 9, 7);
        pen.path(6.4f, 5.6f, 7.8f, 4.2f, 9.6f, 3.6f, 11.6f, 4.4f, 12.4f, 6.4f, 11.8f, 8.2f, 10.4f, 9.6f);
        pen.path(9.6f, 10.4f, 8.2f, 11.8f, 6.4f, 12.4f, 4.4f, 11.6f, 3.6f, 9.6f, 4.2f, 7.8f, 5.6f, 6.4f);
    });

    private final IconPen.Drawing drawing;

    Icons(IconPen.Drawing drawing) {
        this.drawing = drawing;
    }

    @Override
    public void draw(Canvas canvas, float x, float y, float size, int argb) {
        if ((argb >>> 24) == 0 || size <= 0) return;
        drawing.draw(new IconPen(canvas, x, y, size, argb));
    }
}
