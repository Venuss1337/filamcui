# Themes

A `Theme` is a complete visual identity: tokens plus a style per slot. Set one on a screen with `setTheme`, on a HUD with `theme`, or on any element with `theme(...)`, which applies to its subtree. There is no global theme to mutate: two screens, or two parts of one screen, can use different themes at the same time.

## Built-in themes

| Theme | Character |
|---|---|
| `Themes.FILA` (default) | FilaScope's dark frosted glass, Inter, hairlines, an ice-blue accent and soft springs. |
| `Themes.GRAPHITE` | Opaque, flat and minimal: neutral greys, a near-white accent, small crisp radii, compact spacing and snappier motion. |
| `Themes.PAPER` | Light: warm opaque paper surfaces, soft shadows and an ink-blue accent. |
| `Themes.CRAFT` | Minecraft's own pixel font, square stone-like controls with bevelled light and hard shadows, vanilla-sized buttons and emerald accents. |

All four use the same components; only tokens and a few slot edits differ. `Themes.all()` lists them, and `Themes.defaultTheme()` returns `FILA`.

## Tokens

| Token | Type | Contents |
|---|---|---|
| `colors()` | `ColorScheme` | Backdrop, surface and raised gradients, sunken, overlay, four text levels, hairline, border, strong border, accent with derived `accentStrong`, `onAccent`, `accentSoft`, `focusRing` and `selection`, status colours (`success`, `warning`, `danger`) and shadow. `tone(Tone)` maps a tone to a colour. |
| `typography()` | `Typography` | A `TextStyle` per `TextRole`, and the line height of wrapped text. |
| `spacing()` | `Spacing` | A spacing scale: `DEFAULT`, `COMPACT`, `ROOMY`. |
| `shape()` | `Shape` | Radii (`small`, `medium`, `large`, `panel`), whether controls are pill-shaped, and the hairline width: `SOFT`, `CRISP`, `SQUARE`. |
| `sizes()` | `Sizes` | Control heights per `ControlSize`, icon size and similar: `DEFAULT`, `COMFORTABLE`, `VANILLA`. |
| `surfaces()` | `Surfaces` | Panel treatment (`FROSTED`, `CLEAR`, `SOLID`), frost, grain, key light and three shadow depths. |
| `motion()` | `MotionTokens` | The springs and tweens components use: `quick`, `glide`, `settle`, `flow`, fade and enter. `DEFAULT`, `SNAPPY`. |
| `interactionSounds()` | `boolean` | Whether controls play Minecraft's click sound. |

Custom components should read tokens rather than literal values, so they follow every theme: `context.theme().colors().accent()`, `theme.shape().large()`, `theme.font(TextRole.CAPTION)`.

## Deriving a theme

`toBuilder()` starts from an existing theme. Changing the accent recomputes the colours derived from it:

```java
static final Theme EMERALD = Themes.FILA.toBuilder()
    .name("Emerald")
    .accent(0xFF3FCF8E)
    .build();
```

Other useful edits: `treatment(Surfaces.Treatment.CLEAR)` for glass without blur, `typography(Typography.inter(1.15f))` for larger text, `sizes(Sizes.COMFORTABLE)`, `motion(MotionTokens.SNAPPY)`, and `style(slot, edit)` for any slot.

## Building a theme

```java
static final Theme TERMINAL = Theme.builder()
    .name("Terminal")
    .dark(true)
    .colors(ColorScheme.builder()
        .backdrop(0xD0000000)
        .surface(0xFF050805, 0xFF050805)
        .raised(0xFF0C140C, 0xFF0C140C)
        .sunken(0xFF020302)
        .overlay(0xFF0A100A)
        .text(0xFFB6F7B0, 0xFF7BC775, 0xFF4E8A4A, 0xFF2D4F2B)
        .lines(0xFF143014, 0xFF1E4A1E, 0xFF2E6B2E)
        .accent(0xFF5CFF5C)
        .status(0xFF5CFF5C, 0xFFE8E85C, 0xFFFF5C5C)
        .shadow(0x00000000)
        .build())
    .typography(Typography.minecraft())
    .shape(Shape.SQUARE)
    .treatment(Surfaces.Treatment.SOLID)
    .style(Slots.BUTTON_PRIMARY, style -> style.foreground(0xFF000000))
    .build();
```

Check text contrast when choosing colours: body text should keep at least 4.5:1 against its surface. `Colors.contrast(a, b)` computes the WCAG ratio; the unit tests check the built-in themes with it.

## Part of a tree

```java
card(heading("Light preview"), text("This card uses the Paper theme inside a dark screen."))
    .theme(Themes.PAPER);
```

The subtree resolves every slot and token from the nearer theme. Overlays anchored to an element inside it, such as menus, popovers and select lists, use that element's theme. Dialogs, toasts and overlays placed at a point use the root's theme.

## Switching at runtime

`UiScreen.setTheme`, `UiHud.theme` and `UiRoot.setTheme` can be called while the interface is open. Styles are re-resolved and animate to the new values; nothing is rebuilt. The showcase's theme menu works this way.
