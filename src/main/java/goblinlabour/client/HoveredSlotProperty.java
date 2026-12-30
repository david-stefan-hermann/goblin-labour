package goblinlabour.client;

import com.mojang.serialization.MapCodec;
import goblinlabour.GoblinLabour;
import goblinlabour.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Item model condition {@code goblinlabour:hovered}: true while the stack sits in the container slot under the
 * mouse. The blank and the head use it to open their eyes when looked at.
 */
public record HoveredSlotProperty() implements ConditionalItemModelProperty {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(GoblinLabour.MOD_ID, "hovered");
    public static final MapCodec<HoveredSlotProperty> MAP_CODEC = MapCodec.unit(new HoveredSlotProperty());

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                       ItemDisplayContext context) {
        if (context != ItemDisplayContext.GUI
                || !(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> screen)) {
            return false;
        }
        SlotWidget hovered = ((AbstractContainerScreenAccessor) screen).goblinlabour$hoveredSlot();
        // identity, not equality: only the hovered slot's own stack, not every equal stack on screen
        return hovered != null && hovered.slot().getItem() == stack;
    }

    @Override
    public MapCodec<HoveredSlotProperty> type() {
        return MAP_CODEC;
    }
}
