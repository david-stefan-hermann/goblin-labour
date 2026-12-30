package goblinlabour.client;

import net.minecraft.client.Minecraft;

import goblinlabour.GoblinLabour;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;

public final class GoblinLabourClient implements ClientModInitializer {
    public static final ModelLayerLocation GOBLIN_LAYER = new ModelLayerLocation(GoblinLabour.id("goblin"), "main");
    private static final WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> SCREENS =
            (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
    private static final WritableRegistry<BlockEntityRendererProvider<?, ?>> RENDERERS =
            (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;

    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(GOBLIN_LAYER, GoblinModel::createBodyLayer);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, GoblinLabour.GOBLIN, GoblinRenderer::new);
        ModelLayerRegistry.registerModelLayer(GoblinChestLayers.SINGLE, GoblinChestLayers::single);
        ModelLayerRegistry.registerModelLayer(GoblinChestLayers.DOUBLE, GoblinChestLayers::doubleChest);
        BlockEntityRenderers.register(RENDERERS, GoblinLabour.GOBLIN_CHEST_BLOCK_ENTITY, GoblinChestRenderer::new);
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, GoblinChestSpecialRenderer.ID,
                GoblinChestSpecialRenderer.Unbaked.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, HoveredSlotProperty.ID, HoveredSlotProperty.MAP_CODEC);
        MenuScreens.register(SCREENS, GoblinLabour.GOBLIN_MENU, GoblinInventoryScreen::new);
        MenuScreens.register(SCREENS, GoblinLabour.BED_MENU, GoblinBedScreen::new);
        MenuScreens.register(SCREENS, GoblinLabour.STAFF_MENU, StaffScreen::new);
        MenuScreens.register(SCREENS, GoblinLabour.RING_MENU, RingScreen::new);
        MenuScreens.register(SCREENS, GoblinLabour.MILK_CHURN_MENU, MilkChurnScreen::new);
        MenuScreens.register(SCREENS, GoblinLabour.MILK_CAN_EXPANSION_MENU, MilkChurnScreen::new);
        // how milk looks where other mods draw fluids (storage screens, tanks): the milk of the can's model
        Material milk = new Material(GoblinLabour.id("block/milk_can_milk"));
        FluidRenderingRegistry.register(GoblinLabour.MILK_FLUID, new FluidModel.Unbaked(milk, milk, null, null));
        MenuScreens.register(SCREENS, GoblinLabour.GOBLIN_CHEST_MENU, GoblinChestScreen::new);
        ClientTickEvents.END_CLIENT_TICK.register(HomeZoneParticles::tick);
        goblinlabour.entity.GoblinEntity.setClientStaffCheck(goblin -> Minecraft.getInstance().player != null
                && Minecraft.getInstance().player.getMainHandItem().is(GoblinLabour.GOBLIN_STAFF));
        DevClientHooks.init();
    }
}
