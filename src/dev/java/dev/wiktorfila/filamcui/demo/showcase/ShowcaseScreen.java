package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.animation.MotionPreferences;
import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.PageSwitcher;
import dev.wiktorfila.filamcui.components.Sidebar;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Themes;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The FilaMCUI showcase: one glass application with a sidebar of sections, a live theme switch and a reduced
 * motion switch, built only with the public API. F8 opens it in the development client.
 */
public final class ShowcaseScreen extends UiScreen {
    enum Section {
        OVERVIEW("Overview", Icons.HOME),
        CONTROLS("Controls", Icons.SETTINGS),
        FORMS("Forms", Icons.EDIT),
        TYPOGRAPHY("Typography", Icons.LIST),
        LAYOUT("Layout", Icons.GRID),
        DATA("Data", Icons.CHART),
        OVERLAYS("Overlays", Icons.COPY),
        MOTION("Motion", Icons.PLAY),
        STATE("State", Icons.REFRESH),
        CUSTOM("Custom", Icons.PALETTE),
        MINECRAFT("Minecraft", Icons.CUBE),
        EXAMPLES("Examples", Icons.STAR);

        final String title;
        final Icon icon;

        Section(String title, Icon icon) {
            this.title = title;
            this.icon = icon;
        }
    }

    private final State<Section> section;
    private final State<Theme> theme = State.of(Themes.FILA);

    public ShowcaseScreen(Screen parent) {
        this(parent, Section.OVERVIEW);
    }

    ShowcaseScreen(Screen parent, Section initial) {
        super(Component.literal("FilaMCUI showcase"), parent);
        section = State.of(initial);
        setPausesGame(false);
    }

    /** Opens on a section, for screenshots. */
    public static ShowcaseScreen at(Screen parent, String sectionName, Theme theme) {
        ShowcaseScreen screen = new ShowcaseScreen(parent, Section.valueOf(sectionName));
        screen.theme.set(theme);
        screen.setTheme(theme);
        return screen;
    }

    @Override
    protected Element<?> build() {
        Sidebar<Section> navigation = sidebar();
        navigation.section("Components");
        for (Section entry : List.of(Section.OVERVIEW, Section.CONTROLS, Section.FORMS, Section.TYPOGRAPHY, Section.LAYOUT,
            Section.DATA, Section.OVERLAYS)) {
            navigation.item(entry, entry.icon, entry.title);
        }
        navigation.section("Framework");
        for (Section entry : List.of(Section.MOTION, Section.STATE, Section.CUSTOM, Section.MINECRAFT, Section.EXAMPLES)) {
            navigation.item(entry, entry.icon, entry.title);
        }
        navigation.bind(section).width(104);

        var themePicker = select(Themes.all(), Theme::name).bind(theme).size(ControlSize.SMALL).width(78);

        var header = row(
            logoMark(),
            title("FilaMCUI"),
            badge("2.0").margin(0, 0, 0, 2),
            spacer(),
            caption("Reduce motion"),
            toggle().bind(MotionPreferences::reducedMotion, MotionPreferences::setReducedMotion),
            themePicker.margin(0, 0, 0, 6),
            iconButton(Icons.CLOSE).variant(ButtonVariant.GHOST).tooltip("Close", "Esc").onClick(this::close)
        ).gap(6).align(Align.CENTER);

        var pages = new PageSwitcher<>(List.of(Section.values()), section, this::page).grow(1);
        var body = row(navigation, verticalSeparator(), pages).gap(12).align(Align.STRETCH).grow(1);

        return panel(header, separator(), body)
            // The theme picker edits state; the panel applies it to the whole screen.
            .watch(theme, this::setTheme)
            .gap(10)
            .padding(14, 16, 14, 16)
            .widthPercent(94).maxWidth(700)
            .heightPercent(92).maxHeight(420)
            .anchor(Anchor.CENTER);
    }

    /** The product mark: a small lens with a lit rim, after FilaScope's. */
    private static Element<?> logoMark() {
        return stack(
            stack().size(11, 11).style(s -> s.background(0xFF8CC2F5, 0xFF3F6FB8, 120).radius(5.5f).border(0.5f, 0x99FFFFFF)
                .light(1).shadow(new Material.Shadow(4, 0, 1, 0x4D000000))),
            stack().size(4.6f, 4.6f).style(s -> s.background(0xE6F5F9FF).radius(2.3f))
        ).center();
    }

    private Element<?> page(Section entry) {
        return switch (entry) {
            case OVERVIEW -> OverviewSection.build(this);
            case CONTROLS -> ControlsSection.build();
            case FORMS -> FormsSection.build();
            case TYPOGRAPHY -> TypographySection.build();
            case LAYOUT -> LayoutSection.build();
            case DATA -> DataSection.build();
            case OVERLAYS -> OverlaysSection.build();
            case MOTION -> MotionSection.build();
            case STATE -> StateSection.build();
            case CUSTOM -> CustomSection.build();
            case MINECRAFT -> MinecraftSection.build();
            case EXAMPLES -> ExamplesSection.build(this);
        };
    }

    void showSection(Section target) {
        section.set(target);
    }
}
