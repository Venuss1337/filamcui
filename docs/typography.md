# Typography

## Inter

FilaMCUI bundles [Inter](https://rsms.me/inter/) by Rasmus Andersson, under the SIL Open Font License 1.1 (the licence text ships in the JAR at `META-INF/licenses/inter-ofl.txt`). The bundled files are the subsets FilaScope uses: Inter Regular, Medium and SemiBold and Inter Display Light and Regular, each with 435 characters covering Basic Latin, Latin-1, Latin Extended-A, Greek, common punctuation, arrows and a few symbols, with tabular figures so changing numbers don't shift.

Text is rasterised by FreeType at the real pixel size for the current GUI scale, with light hinting, pixel-snapped baselines and kerning, and cached in a shared glyph atlas. It stays sharp at every GUI scale.

## Text roles

Components and `Text` choose fonts by **role**, and the theme's `Typography` maps roles to fonts. The default scale, `Typography.inter(1)`, is FilaScope's dense desktop scale, designed for GUI scales 2 to 4. Sizes are GUI units; Minecraft's own text is 9 units per line.

| Role | Default font | Use |
|---|---|---|
| `DISPLAY` | Inter Display Light 30 | Hero numbers. |
| `HEADLINE` | Inter Display Regular 14 | Figures and large headings. |
| `TITLE` | Inter SemiBold 9.5 | Screen and panel titles. |
| `HEADING` | Inter SemiBold 7.5 | Section headings. |
| `BODY` | Inter Regular 6.5 | Ordinary text. |
| `BODY_STRONG` | Inter Medium 6.5 | Emphasis, control labels. |
| `VALUE` | Inter Medium 7 | Readings. |
| `CAPTION` | Inter Regular 5.5 | Secondary lines and descriptions. |
| `CAPTION_STRONG` | Inter Medium 5.5 | Small emphasis, badges. |
| `LABEL` | Inter SemiBold 4.75, tracked | Small uppercase section labels. |

`Typography.inter(1.15f)` multiplies every size, for interfaces read from further away. `Typography.minecraft()` uses Minecraft's font at whole multiples of its native size, which keeps its pixels square; the Craft theme uses it.

## Paragraphs

`Text` wraps at the width it gets, breaking lines where Unicode allows (`java.text.BreakIterator` rules) and never inside a grapheme cluster. A word longer than the line is split between graphemes.

- `singleLine()` keeps one line and ends it with an ellipsis if it doesn't fit.
- `maxLines(n)` wraps up to `n` lines; the last ends with an ellipsis.
- Wrapped lines use the theme's line height (1.4 by default); a single line is only as tall as the text needs, so labels centre well in controls.
- `align(Canvas.Align.CENTER)` or `center()` centres lines.

## Missing characters

When a character isn't in Inter, such as Cyrillic or CJK text, that run is drawn with Minecraft's font (which includes Unifont) at a matching cap height, so every language still renders. `TextStyle.covers(text)` reports whether a style covers a string. For full coverage in another script, use your own font (below) or `Typography.minecraft()`.

## Minecraft text

Text that comes from the game (chat components, server descriptions, translated item names) should keep its formatting. `minecraftText(component)` draws a `Component` with Minecraft's font, colours, styles and resource-pack fonts. Use `scale(2)` for larger text with crisp pixels.

## Your own fonts

Put a TrueType file in your mod's resources and create a `Typeface`:

```java
static final Typeface BODY = new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body.ttf"));
static final TextStyle LABEL = BODY.at(6.5f);
```

Use it for one text with `text("...").font(LABEL)`, or build a `FontFamily` with a typeface per weight and a `Typography` from it for a whole theme:

```java
FontFamily family = FontFamily.builder()
    .weight(FontWeight.REGULAR, new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body_regular.ttf")))
    .weight(FontWeight.SEMIBOLD, new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body_semibold.ttf")))
    .build();
return Typography.inter(1).toBuilder()
    .role(TextRole.BODY, family.style(FontWeight.REGULAR, 6.5f))
    .role(TextRole.TITLE, family.style(FontWeight.SEMIBOLD, 9.5f))
    .build();
```

A family returns the nearest weight it has. Positioning uses the font's advances and its `kern` table; OpenType features such as ligatures aren't shaped, so bake tabular figures or other features into the font when subsetting it (FilaScope's `tools/subset_fonts.py` shows how). Fonts are released on resource reload, so a resource pack can replace them.

Respect your font's licence when distributing it; Inter's OFL requires shipping the licence text with the font.
