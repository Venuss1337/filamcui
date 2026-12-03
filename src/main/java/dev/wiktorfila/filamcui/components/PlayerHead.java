package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * A player's face from their skin, with the hat layer, as in the vanilla player list.
 *
 * <ul>
 *   <li>{@code Ui.playerHead("Notch")} or {@code Ui.playerHead(uuid)} resolves the profile in the background.
 *   Until the skin arrives the default skin shows, then the face updates by itself.</li>
 *   <li>{@link #ofLocalPlayer()} shows the person playing.</li>
 * </ul>
 *
 * <p>Faces are 8 by 8 pixel textures, so sizes that are multiples of 8 stay crisp. They are drawn by Minecraft and
 * hidden while faded below half opacity.
 */
public final class PlayerHead extends Element<PlayerHead> {
    private final Supplier<PlayerSkin> skin;
    private float side = 16;

    private PlayerHead(Supplier<PlayerSkin> skin, String name) {
        this.skin = skin;
        shrink(0);
        if (name != null) label(name).tooltip(name);
    }

    /** A head resolved by player name. */
    public static PlayerHead of(String name) {
        ResolvableProfile profile = ResolvableProfile.createUnresolved(Objects.requireNonNull(name));
        return new PlayerHead(() -> skinOf(profile), name);
    }

    public static PlayerHead of(UUID id) {
        ResolvableProfile profile = ResolvableProfile.createUnresolved(Objects.requireNonNull(id));
        return new PlayerHead(() -> skinOf(profile), null);
    }

    /** The face of the person playing. */
    public static PlayerHead ofLocalPlayer() {
        Minecraft minecraft = Minecraft.getInstance();
        return new PlayerHead(() -> minecraft.player != null
            ? minecraft.player.getSkin()
            : skinOf(ResolvableProfile.createResolved(minecraft.getGameProfile())), minecraft.getUser().getName());
    }

    private static PlayerSkin skinOf(ResolvableProfile profile) {
        // The render cache resolves profiles asynchronously and returns the default skin meanwhile.
        return Minecraft.getInstance().playerSkinRenderCache().getOrDefault(profile).playerSkin();
    }

    public PlayerHead size(float units) {
        side = units;
        markLayoutDirty();
        return this;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(side, side);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        if (!context.hasCanvas() || context.canvas().opacity() < 0.5f) return;
        var graphics = context.canvas().graphics();
        float size = Math.min(context.width(), context.height());
        // The vanilla extractor works in whole units at 8 by 8 texels; scale a unit-sized face to the target size.
        graphics.pose().pushMatrix().translate(context.x(), context.y()).scale(size / 8f, size / 8f);
        try {
            PlayerFaceExtractor.extractRenderState(graphics, skin.get(), 0, 0, 8);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
