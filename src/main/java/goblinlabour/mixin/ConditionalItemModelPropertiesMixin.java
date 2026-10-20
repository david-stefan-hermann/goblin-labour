package goblinlabour.mixin;

import com.mojang.serialization.MapCodec;
import goblinlabour.client.HoveredSlotProperty;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the item model condition {@code goblinlabour:hovered}. Like {@link SpecialModelRenderersMixin} it has to
 * happen in {@code bootstrap}, before the item model files are parsed.
 */
@Mixin(ConditionalItemModelProperties.class)
public class ConditionalItemModelPropertiesMixin {
    @Shadow
    @Final
    private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ConditionalItemModelProperty>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void goblinlabour$addHovered(CallbackInfo ci) {
        ID_MAPPER.put(HoveredSlotProperty.ID, HoveredSlotProperty.MAP_CODEC);
    }
}
