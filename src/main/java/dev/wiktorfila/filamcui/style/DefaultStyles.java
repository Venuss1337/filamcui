package dev.wiktorfila.filamcui.style;

import static dev.wiktorfila.filamcui.animation.Colors.darken;
import static dev.wiktorfila.filamcui.animation.Colors.lighten;
import static dev.wiktorfila.filamcui.animation.Colors.multiplyAlpha;
import static dev.wiktorfila.filamcui.animation.Colors.withAlpha;

import dev.wiktorfila.filamcui.geometry.Insets;
import dev.wiktorfila.filamcui.render.Material;

/**
 * The default look of every built-in component part, computed from a theme's tokens. This class is FilaMCUI's
 * design language in code: read it to see how a component is meant to look, and override slots in a theme to
 * change it.
 *
 * <h2>Principles, inherited from FilaScope</h2>
 * <ul>
 *   <li>One panel carries the material. Glass, grain and the key light belong to panels; controls resting on a
 *   panel are quiet, slightly lighter films with a hairline rim, so the panel stays the hero.</li>
 *   <li>Typography and hairlines do the structural work. Cards are used sparingly; groups are usually separated
 *   by space, a label and a hairline.</li>
 *   <li>The accent marks what is interactive or selected and nothing else. Status colors appear only with a
 *   label or icon.</li>
 *   <li>Hover brightens, press dims and shrinks slightly, focus draws the accent rim, disabled fades. The same
 *   vocabulary applies to every control.</li>
 *   <li>Overlays (popovers, menus, tooltips, dialogs) are nearly opaque and never frosted: frost samples the world,
 *   not the panel beneath, so a frosted overlay would read as a hole.</li>
 * </ul>
 */
final class DefaultStyles {
    private DefaultStyles() {}

    // Panels and containers

    static StyleSet panel(Theme theme) {
        ColorScheme c = theme.colors();
        Surfaces s = theme.surfaces();
        StyleSet.Builder panel = StyleSet.builder()
            .radius(theme.shape().panel())
            .padding(theme.spacing().xl())
            .border(theme.shape().line(), c.borderStrong())
            .foreground(c.text());
        switch (s.treatment()) {
            case FROSTED -> panel.background(c.surface(), c.surfaceEnd(), 112)
                .frost(s.frost()).grain(s.grain()).light(s.panelLight()).shadow(s.high());
            case CLEAR -> panel.background(multiplyAlpha(c.surface(), 1.3f), multiplyAlpha(c.surfaceEnd(), 1.18f), 112)
                .grain(s.grain() * 0.7f).light(s.panelLight() * 0.95f).shadow(s.high())
                .borderColor(multiplyAlpha(c.borderStrong(), 0.9f));
            case SOLID -> panel.background(opaque(c.surface()), opaque(c.surfaceEnd()), 112)
                .grain(0).light(s.panelLight() * 0.7f).shadow(s.medium())
                .borderColor(multiplyAlpha(c.borderStrong(), 0.75f));
        }
        return panel.build();
    }

    /** A lighter grouping container on a panel. Use sparingly; space and hairlines group most content. */
    static StyleSet card(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.raised(), 0.75f), multiplyAlpha(c.raisedEnd(), 0.6f), 90)
            .border(theme.shape().line(), c.hairline())
            .light(theme.surfaces().controlLight() * 0.5f)
            .radius(theme.shape().medium() + 2)
            .padding(theme.spacing().lg())
            .foreground(c.text())
            .hovered(h -> h.borderColor(c.border()))
            .build();
    }

    /** A sunken area: plot backgrounds, segmented tracks, previews. */
    static StyleSet well(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(c.sunken(), multiplyAlpha(c.sunken(), 0.55f), 90)
            .border(theme.shape().line(), multiplyAlpha(c.hairline(), 0.65f))
            .radius(theme.shape().medium())
            .build();
    }

    /** The compact panel of an in-game HUD: clear glass, never frosted, so it costs a single plain surface. */
    static StyleSet hud(Theme theme) {
        ColorScheme c = theme.colors();
        boolean solid = theme.surfaces().treatment() == Surfaces.Treatment.SOLID;
        return StyleSet.builder()
            .background(solid ? opaque(c.surface()) : multiplyAlpha(c.surface(), 1.05f),
                solid ? opaque(c.surfaceEnd()) : multiplyAlpha(c.surfaceEnd(), 1.0f), 120)
            .grain(solid ? 0 : theme.surfaces().grain() * 0.65f)
            .border(theme.shape().line(), multiplyAlpha(c.borderStrong(), 0.78f))
            .light(theme.surfaces().panelLight() * 0.88f)
            .radius(theme.shape().medium() + 2)
            .padding(theme.spacing().md())
            .foreground(c.text())
            .build();
    }

    static StyleSet separator(Theme theme) {
        return StyleSet.builder().background(theme.colors().hairline()).build();
    }

    static StyleSet scrim(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder().background(multiplyAlpha(c.backdrop(), 0.85f), c.backdrop(), 90).build();
    }

    // Buttons

    static StyleSet buttonSecondary(Theme theme) {
        ColorScheme c = theme.colors();
        return control(theme)
            .background(c.raised(), c.raisedEnd(), 90)
            .border(theme.shape().line(), c.border())
            .light(theme.surfaces().controlLight())
            .foreground(c.text())
            .hovered(h -> h.background(multiplyAlpha(c.raised(), 1.6f), multiplyAlpha(c.raisedEnd(), 1.6f), 90)
                .borderColor(multiplyAlpha(c.border(), 1.25f)).light(Math.min(1, theme.surfaces().controlLight() + 0.4f)))
            .pressed(p -> p.background(multiplyAlpha(c.raised(), 0.8f), multiplyAlpha(c.raisedEnd(), 0.9f), 90)
                .scale(theme.motion().pressScale()))
            .disabled(d -> d.background(multiplyAlpha(c.raised(), 0.5f), multiplyAlpha(c.raisedEnd(), 0.5f), 90)
                .foreground(c.textDisabled()).borderColor(multiplyAlpha(c.border(), 0.5f)).light(0.2f))
            .build();
    }

    static StyleSet buttonPrimary(Theme theme) {
        ColorScheme c = theme.colors();
        int top = lighten(c.accent(), 0.04);
        int bottom = darken(c.accent(), 0.16);
        return control(theme)
            .background(top, bottom, 90)
            .border(theme.shape().line(), withAlpha(lighten(c.accent(), 0.35), 0.75f))
            .light(Math.min(1, theme.surfaces().controlLight() + 0.25f))
            .foreground(c.onAccent())
            .shadow(theme.surfaces().low())
            .hovered(h -> h.background(lighten(c.accent(), 0.14), darken(c.accent(), 0.06), 90))
            .pressed(p -> p.background(darken(c.accent(), 0.08), darken(c.accent(), 0.22), 90)
                .scale(theme.motion().pressScale()))
            .disabled(d -> d.background(withAlpha(c.accent(), 0.3f), withAlpha(c.accent(), 0.22f), 90)
                .foreground(multiplyAlpha(c.onAccent(), 0.5f)).noShadow().light(0.2f))
            .build();
    }

    /** FilaScope's primary: the accent as a translucent tint, for calls to action that should not shout. */
    static StyleSet buttonTinted(Theme theme) {
        ColorScheme c = theme.colors();
        return control(theme)
            .background(withAlpha(c.accent(), 0.3f), withAlpha(c.accent(), 0.2f), 90)
            .border(theme.shape().line(), withAlpha(c.accent(), 0.5f))
            .light(theme.surfaces().controlLight())
            .foreground(c.text())
            .hovered(h -> h.background(withAlpha(c.accent(), 0.44f), withAlpha(c.accent(), 0.3f), 90)
                .borderColor(withAlpha(c.accent(), 0.7f)).light(1))
            .pressed(p -> p.background(withAlpha(c.accent(), 0.24f), withAlpha(c.accent(), 0.16f), 90)
                .scale(theme.motion().pressScale()))
            .disabled(d -> d.background(withAlpha(c.accent(), 0.14f), withAlpha(c.accent(), 0.09f), 90)
                .foreground(c.textDisabled()).borderColor(withAlpha(c.accent(), 0.25f)))
            .build();
    }

    static StyleSet buttonOutlined(Theme theme) {
        ColorScheme c = theme.colors();
        return control(theme)
            .background(0)
            .border(Math.max(theme.shape().line(), 0.6f), multiplyAlpha(c.border(), 1.6f))
            .foreground(c.text())
            .hovered(h -> h.background(multiplyAlpha(c.raised(), 0.8f), multiplyAlpha(c.raisedEnd(), 0.8f), 90)
                .borderColor(multiplyAlpha(c.border(), 2.2f)))
            .pressed(p -> p.background(multiplyAlpha(c.raised(), 0.5f)).scale(theme.motion().pressScale()))
            .disabled(d -> d.foreground(c.textDisabled()).borderColor(multiplyAlpha(c.border(), 0.7f)))
            .build();
    }

    /** No chrome until hovered. FilaScope's quiet buttons. */
    static StyleSet buttonGhost(Theme theme) {
        ColorScheme c = theme.colors();
        return control(theme)
            .background(0)
            .foreground(c.textSecondary())
            .hovered(h -> h.background(c.raised(), c.raisedEnd(), 90)
                .border(theme.shape().line(), multiplyAlpha(c.border(), 0.8f)).foreground(c.text())
                .light(theme.surfaces().controlLight()))
            .pressed(p -> p.background(multiplyAlpha(c.raised(), 0.7f)).scale(theme.motion().pressScale()))
            .disabled(d -> d.foreground(c.textDisabled()))
            .build();
    }

    static StyleSet buttonDanger(Theme theme) {
        ColorScheme c = theme.colors();
        int ink = theme.dark() ? lighten(c.danger(), 0.45) : darken(c.danger(), 0.2);
        return control(theme)
            .background(withAlpha(c.danger(), 0.26f), withAlpha(c.danger(), 0.17f), 90)
            .border(theme.shape().line(), withAlpha(c.danger(), 0.55f))
            .light(theme.surfaces().controlLight())
            .foreground(ink)
            .hovered(h -> h.background(withAlpha(c.danger(), 0.4f), withAlpha(c.danger(), 0.28f), 90)
                .borderColor(withAlpha(c.danger(), 0.8f)))
            .pressed(p -> p.background(withAlpha(c.danger(), 0.2f)).scale(theme.motion().pressScale()))
            .disabled(d -> d.background(withAlpha(c.danger(), 0.1f)).foreground(c.textDisabled())
                .borderColor(withAlpha(c.danger(), 0.25f)))
            .build();
    }

    /** Shared by every control: corners, typography, padding and the focus rim. */
    private static StyleSet.Builder control(Theme theme) {
        ColorScheme c = theme.colors();
        float height = theme.sizes().controlMedium();
        float focusWidth = Math.max(0.75f, theme.shape().line() * 1.5f);
        return StyleSet.builder()
            .radius(theme.shape().controlsRounded() ? Style.PILL : theme.shape().medium())
            .font(theme.font(TextRole.BODY_STRONG))
            .padding(Insets.symmetric(0, Math.round(height * 0.62f)))
            .focused(f -> f.border(focusWidth, c.focusRing()))
            // Toggle buttons and selected tools: an accent tint, like a chip that is on.
            .checked(k -> k.background(withAlpha(c.accent(), 0.3f), withAlpha(c.accent(), 0.2f), 90)
                .borderColor(withAlpha(c.accent(), 0.65f)).foreground(c.text()));
    }

    // Two-state controls

    static StyleSet switchTrack(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(c.border(), multiplyAlpha(c.border(), 0.62f), 90)
            .border(theme.shape().line(), multiplyAlpha(c.hairline(), 1.35f))
            .light(0.7f)
            .radius(theme.shape().controlsRounded() ? Style.PILL : theme.shape().small())
            .hovered(h -> h.background(multiplyAlpha(c.border(), 1.35f), multiplyAlpha(c.border(), 0.85f), 90))
            .checked(k -> k.background(c.accentStrong(), darken(c.accentStrong(), 0.1), 90))
            .focused(f -> f.border(Math.max(0.75f, theme.shape().line() * 1.5f), c.focusRing()))
            .disabled(d -> d.opacity(0.45f))
            .build();
    }

    /** The moving knob of a switch and the thumb of a slider. */
    static StyleSet thumb(Theme theme) {
        Material.Shadow rest = new Material.Shadow(2.5f, 0, 0.7f, 0x59000000);
        Material.Shadow raised = new Material.Shadow(3.5f, 0, 0.9f, 0x66000000);
        return StyleSet.builder()
            .background(0xFFFFFFFF, 0xFFE3E9F0, 90)
            .border(0.4f, 0x33000000)
            .shadow(rest)
            .light(0.6f)
            .radius(theme.shape().controlsRounded() ? Style.PILL : theme.shape().small())
            .hovered(h -> h.shadow(raised))
            .pressed(p -> p.background(0xFFF1F4F8, 0xFFD9E0E8, 90))
            .disabled(d -> d.opacity(0.6f).shadow(rest))
            .build();
    }

    static StyleSet checkbox(Theme theme) {
        ColorScheme c = theme.colors();
        float line = Math.max(0.6f, theme.shape().line());
        return StyleSet.builder()
            .background(multiplyAlpha(c.sunken(), 1.2f), multiplyAlpha(c.sunken(), 0.8f), 90)
            .border(line, multiplyAlpha(c.border(), 1.9f))
            .radius(theme.shape().small())
            .foreground(c.onAccent())
            .hovered(h -> h.borderColor(c.textTertiary()))
            .checked(k -> k.background(c.accentStrong(), darken(c.accentStrong(), 0.12), 90)
                .borderColor(withAlpha(lighten(c.accent(), 0.2), 0.9f)).light(0.6f))
            .focused(f -> f.border(Math.max(0.75f, line * 1.4f), c.focusRing()))
            .error(e -> e.borderColor(c.danger()))
            .disabled(d -> d.opacity(0.45f))
            .build();
    }

    static StyleSet radio(Theme theme) {
        return checkbox(theme).toBuilder().radius(Style.PILL).build();
    }

    // Sliders and progress

    static StyleSet sliderTrack(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.border(), 1.1f))
            .radius(Style.PILL)
            .disabled(d -> d.opacity(0.5f))
            .build();
    }

    static StyleSet sliderFill(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(c.accent())
            .radius(Style.PILL)
            .disabled(d -> d.background(multiplyAlpha(c.accent(), 0.4f)))
            .build();
    }

    static StyleSet progressTrack(Theme theme) {
        return StyleSet.builder().background(multiplyAlpha(theme.colors().border(), 0.7f)).radius(Style.PILL).build();
    }

    static StyleSet progressFill(Theme theme) {
        return StyleSet.builder().background(theme.colors().accent()).radius(Style.PILL).build();
    }

    // Text entry

    static StyleSet textField(Theme theme) {
        ColorScheme c = theme.colors();
        float line = theme.shape().line();
        return StyleSet.builder()
            .background(multiplyAlpha(c.sunken(), 1.15f), multiplyAlpha(c.sunken(), 0.85f), 90)
            .border(line, c.border())
            .radius(theme.shape().medium())
            .font(theme.font(TextRole.BODY))
            .foreground(c.text())
            .padding(Insets.symmetric(0, theme.spacing().sm()))
            .hovered(h -> h.borderColor(multiplyAlpha(c.border(), 1.5f)))
            .focused(f -> f.border(Math.max(0.75f, line * 1.5f), c.focusRing())
                .background(multiplyAlpha(c.sunken(), 1.45f), multiplyAlpha(c.sunken(), 1.1f), 90))
            .error(e -> e.borderColor(c.danger()))
            .disabled(d -> d.opacity(0.5f))
            .build();
    }

    // Selection groups: segmented controls, tabs, chips

    static StyleSet track(Theme theme) {
        return well(theme).toBuilder()
            .radius(theme.shape().controlsRounded() ? Style.PILL : theme.shape().medium())
            .build();
    }

    /** The lens that marks a selection: slightly brighter glass with a lit rim and a small shadow. */
    static StyleSet indicator(Theme theme) {
        ColorScheme c = theme.colors();
        StyleSet.Builder lens = StyleSet.builder()
            .radius(theme.shape().controlsRounded() ? Style.PILL : Math.max(0, theme.shape().medium() - 1))
            .shadow(theme.surfaces().low())
            .light(1);
        if (theme.dark()) {
            lens.background(0x38FFFFFF, 0x14FFFFFF, 90).grain(0.1f).border(theme.shape().line(), 0x5CFFFFFF);
        } else {
            lens.background(0xFFFFFFFF, 0xFFF6F7F9, 90).border(theme.shape().line(), c.border());
        }
        return lens.build();
    }

    static StyleSet segment(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .font(theme.font(TextRole.CAPTION_STRONG))
            .foreground(c.textTertiary())
            .padding(Insets.symmetric(0, theme.spacing().md()))
            .hovered(h -> h.foreground(c.textSecondary()))
            .selected(s -> s.foreground(c.text()))
            .disabled(d -> d.foreground(c.textDisabled()))
            .build();
    }

    static StyleSet tab(Theme theme) {
        return segment(theme).toBuilder().font(theme.font(TextRole.BODY_STRONG)).padding(Insets.symmetric(0, 9)).build();
    }

    static StyleSet chip(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.raised(), 0.6f), multiplyAlpha(c.raisedEnd(), 0.5f), 90)
            .border(theme.shape().line(), multiplyAlpha(c.border(), 0.9f))
            .radius(theme.shape().controlsRounded() ? Style.PILL : theme.shape().small())
            .font(theme.font(TextRole.CAPTION_STRONG))
            .foreground(c.textTertiary())
            .padding(Insets.symmetric(0, 6))
            .light(0.5f)
            .hovered(h -> h.foreground(c.textSecondary()).background(c.raised(), c.raisedEnd(), 90))
            .checked(k -> k.background(withAlpha(c.accent(), 0.25f), withAlpha(c.accent(), 0.16f), 90)
                .borderColor(withAlpha(c.accent(), 0.6f)).foreground(c.text()).light(1))
            .focused(f -> f.border(Math.max(0.75f, theme.shape().line() * 1.5f), c.focusRing()))
            .disabled(d -> d.opacity(0.45f))
            .build();
    }

    // Lists, navigation and tables

    static StyleSet listItem(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(0)
            .radius(theme.shape().small() + 1)
            .font(theme.font(TextRole.BODY))
            .foreground(c.text())
            .padding(Insets.symmetric(theme.spacing().xs(), theme.spacing().sm()))
            .hovered(h -> h.background(multiplyAlpha(c.raised(), 0.85f)))
            .selected(s -> s.background(withAlpha(c.accent(), 0.2f), withAlpha(c.accent(), 0.13f), 90))
            .focused(f -> f.border(Math.max(0.75f, theme.shape().line() * 1.5f), c.focusRing()))
            .disabled(d -> d.foreground(c.textDisabled()))
            .build();
    }

    static StyleSet navItem(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(0)
            .radius(theme.shape().controlsRounded() ? theme.shape().medium() + 1 : theme.shape().small())
            .font(theme.font(TextRole.BODY_STRONG))
            .foreground(c.textSecondary())
            .padding(Insets.symmetric(0, theme.spacing().md()))
            .hovered(h -> h.foreground(c.text()).background(multiplyAlpha(c.raised(), 0.8f)))
            .selected(s -> s.foreground(c.text()))
            .focused(f -> f.border(Math.max(0.75f, theme.shape().line() * 1.5f), c.focusRing()))
            .disabled(d -> d.foreground(c.textDisabled()))
            .build();
    }

    static StyleSet tableHeader(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .font(theme.font(TextRole.LABEL))
            .foreground(c.textTertiary())
            .padding(Insets.symmetric(0, theme.spacing().sm()))
            .hovered(h -> h.foreground(c.textSecondary()))
            .selected(s -> s.foreground(c.text()))
            .build();
    }

    // Overlays

    static StyleSet popover(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(c.overlay(), darken(c.overlay(), 0.18), 90)
            .grain(0.1f)
            .border(theme.shape().line(), multiplyAlpha(c.borderStrong(), 0.9f))
            .shadow(theme.surfaces().medium())
            .light(0.8f)
            .radius(theme.shape().large())
            .padding(theme.spacing().xs())
            .foreground(c.text())
            .build();
    }

    static StyleSet tooltip(Theme theme) {
        return popover(theme).toBuilder()
            .radius(Math.min(theme.shape().large(), theme.shape().small() + 2))
            .padding(Insets.symmetric(3.5f, 5))
            .font(theme.font(TextRole.CAPTION_STRONG))
            .build();
    }

    static StyleSet menuItem(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(0)
            .radius(Math.max(0, theme.shape().large() - theme.spacing().xs()))
            .font(theme.font(TextRole.BODY))
            .foreground(c.text())
            .padding(Insets.symmetric(0, theme.spacing().sm()))
            .hovered(h -> h.background(withAlpha(c.accent(), 0.22f), withAlpha(c.accent(), 0.15f), 90))
            .focused(f -> f.background(withAlpha(c.accent(), 0.22f), withAlpha(c.accent(), 0.15f), 90))
            // Selected marks a keyboard highlight that does not move focus, as in suggestion lists.
            .selected(s -> s.background(withAlpha(c.accent(), 0.22f), withAlpha(c.accent(), 0.15f), 90))
            .disabled(d -> d.foreground(c.textDisabled()))
            .build();
    }

    static StyleSet dialog(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(c.overlay(), darken(c.overlay(), 0.22), 112)
            .grain(theme.surfaces().grain() * 0.5f)
            .border(theme.shape().line(), c.borderStrong())
            .shadow(theme.surfaces().high())
            .light(theme.surfaces().panelLight())
            .radius(Math.max(theme.shape().large(), theme.shape().panel() * 0.7f))
            .padding(theme.spacing().xl())
            .foreground(c.text())
            .build();
    }

    static StyleSet toast(Theme theme) {
        return popover(theme).toBuilder()
            .padding(Insets.symmetric(theme.spacing().sm(), theme.spacing().md()))
            .shadow(theme.surfaces().medium())
            .build();
    }

    // Small marks

    static StyleSet badge(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.raised(), 1.3f))
            .border(theme.shape().line(), c.border())
            .radius(theme.shape().controlsRounded() ? Style.PILL : theme.shape().small())
            .font(theme.font(TextRole.CAPTION_STRONG))
            .foreground(c.textSecondary())
            .padding(Insets.symmetric(1, 4.5f))
            .build();
    }

    static StyleSet keycap(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.raised(), 0.85f), multiplyAlpha(c.raisedEnd(), 0.85f), 90)
            .border(theme.shape().line(), multiplyAlpha(c.border(), 1.1f))
            .light(0.8f)
            .radius(theme.shape().small())
            .font(theme.font(TextRole.CAPTION_STRONG))
            .foreground(c.text())
            .padding(Insets.symmetric(1.5f, 4.5f))
            .build();
    }

    static StyleSet callout(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.raised(), 0.7f))
            .border(theme.shape().line(), c.border())
            .radius(theme.shape().medium())
            .padding(Insets.symmetric(theme.spacing().sm(), theme.spacing().md()))
            .font(theme.font(TextRole.BODY))
            .foreground(c.text())
            .build();
    }

    static StyleSet scrollbar(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.textTertiary(), 0.55f))
            .radius(Style.PILL)
            .hovered(h -> h.background(multiplyAlpha(c.textTertiary(), 0.95f)))
            .pressed(p -> p.background(c.textSecondary()))
            .build();
    }

    static StyleSet skeleton(Theme theme) {
        return StyleSet.builder().background(multiplyAlpha(theme.colors().raised(), 1.25f)).radius(theme.shape().small()).build();
    }

    static StyleSet avatar(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(withAlpha(c.accent(), 0.35f), withAlpha(c.accent(), 0.2f), 120)
            .border(theme.shape().line(), withAlpha(c.accent(), 0.5f))
            .radius(Style.PILL)
            .font(theme.font(TextRole.CAPTION_STRONG))
            .foreground(c.text())
            .build();
    }

    /** A Minecraft inventory-like slot for item stacks. */
    static StyleSet itemSlot(Theme theme) {
        ColorScheme c = theme.colors();
        return StyleSet.builder()
            .background(multiplyAlpha(c.sunken(), 1.3f), multiplyAlpha(c.sunken(), 0.9f), 90)
            .border(theme.shape().line(), multiplyAlpha(c.hairline(), 1.3f))
            .radius(theme.shape().small())
            .hovered(h -> h.background(multiplyAlpha(c.raised(), 1.4f)).borderColor(c.border()))
            .selected(s -> s.borderColor(c.accent()))
            .build();
    }

    /** A translucent color made opaque by compositing it over black, which suits dark themes' solid panels. */
    static int opaque(int argb) {
        int alpha = argb >>> 24;
        if (alpha == 255) return argb;
        int red = (argb >>> 16 & 255) * alpha / 255;
        int green = (argb >>> 8 & 255) * alpha / 255;
        int blue = (argb & 255) * alpha / 255;
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
