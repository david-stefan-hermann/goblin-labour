package goblinlabour.mixin;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reads the slot under the mouse for {@link goblinlabour.client.HoveredSlotProperty}. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Nullable
    @Invoker("getHoveredSlot")
    SlotWidget goblinlabour$hoveredSlot();
}
