package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A Minecraft item stack, drawn by the game's item renderer, so models, enchantment glint and resource packs all
 * apply.
 *
 * <ul>
 *   <li>{@code Ui.item(stack)} draws the bare item at 16 units, its vanilla size. {@link #size} scales it; multiples
 *   of 16 stay pixel-crisp.</li>
 *   <li>{@link #slot()} adds an inventory-like frame from the theme, and {@link #decorations()} the count and
 *   durability bar.</li>
 *   <li>The item's name is its tooltip unless you set another.</li>
 * </ul>
 *
 * <p>Items are rendered by Minecraft and do not fade with surrounding opacity; while a transition fades them below
 * half opacity they are hidden instead.
 *
 * <p>Since Minecraft 26.3, item stacks can only be created once a world's registries have bound item components:
 * on the title screen {@code new ItemStack(...)} throws. Check {@link #itemsAvailable()} before building item
 * content in screens that can open outside a world.
 */
public final class ItemView extends Element<ItemView> {
    private Supplier<ItemStack> stack;
    private float itemSize = 16;
    private boolean slot;
    private boolean decorations;

    public ItemView(ItemStack stack) {
        Objects.requireNonNull(stack);
        this.stack = () -> stack;
        shrink(0);
        tooltip(() -> this.stack.get().getHoverName().getString(), null);
    }

    /** An item that follows a getter, for example the player's selected item. */
    public ItemView(Supplier<ItemStack> stack) {
        this.stack = Objects.requireNonNull(stack);
        shrink(0);
        tooltip(() -> this.stack.get().getHoverName().getString(), null);
    }

    /**
     * True when item stacks can be created: Minecraft binds item components when a world's registries load, and
     * not before, so this is false on the title screen.
     */
    public static boolean itemsAvailable() {
        return BuiltInRegistries.ITEM.wrapAsHolder(Items.STONE).areComponentsBound();
    }

    @Override
    protected Slot defaultSlot() {
        return null;
    }

    public ItemView size(float units) {
        itemSize = units;
        markLayoutDirty();
        return this;
    }

    /** Draws an inventory-like slot behind the item, styled by the theme's item slot. */
    public ItemView slot() {
        slot = true;
        styleSlot(Slots.ITEM_SLOT);
        markLayoutDirty();
        return this;
    }

    /** Draws the stack count and durability bar. */
    public ItemView decorations() {
        decorations = true;
        return this;
    }

    /** Marks the slot as selected, as a hotbar does. */
    public ItemView selected(boolean value) {
        setState(InteractionState.SELECTED, value);
        return this;
    }

    @Override
    protected String defaultLabel() {
        ItemStack current = stack.get();
        return current.isEmpty() ? "Empty slot" : current.getHoverName().getString();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        float inset = slot ? itemSize / 8 : 0;
        return constraints.clamp(itemSize + inset * 2, itemSize + inset * 2);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        ItemStack current = stack.get();
        if (current == null || current.isEmpty()) return;
        float side = Math.min(context.width(), context.height()) - (slot ? itemSize / 4 : 0);
        context.item(current, context.centerX() - side / 2, context.centerY() - side / 2, side, decorations);
    }
}
