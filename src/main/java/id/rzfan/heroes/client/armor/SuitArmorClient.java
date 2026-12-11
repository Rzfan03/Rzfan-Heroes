package id.rzfan.heroes.client.armor;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Wires {@link SuitArmorModels} into every hero suit item: the suit then renders
 * with slim or wide arms following the wearer's own player model, and with the
 * tight skin-layer fit instead of vanilla armor's inflate.
 *
 * <p>Future hero suits only need their armor items added to
 * {@link #registerExtensions} to gain the same slim/wide support.</p>
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SuitArmorClient {

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SuitArmorModels.WIDE_BODY,
                () -> SuitArmorModels.createWide(SuitArmorModels.BODY_DEFORMATION));
        event.registerLayerDefinition(SuitArmorModels.WIDE_HEAD,
                () -> SuitArmorModels.createWide(SuitArmorModels.HEAD_DEFORMATION));
        event.registerLayerDefinition(SuitArmorModels.SLIM_BODY,
                () -> SuitArmorModels.createSlim(SuitArmorModels.BODY_DEFORMATION));
        event.registerLayerDefinition(SuitArmorModels.SLIM_HEAD,
                () -> SuitArmorModels.createSlim(SuitArmorModels.HEAD_DEFORMATION));
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new SuitArmorExtensions(),
                ModItems.GUNDALA_HELMET.get(),
                ModItems.GUNDALA_CHESTPLATE.get(),
                ModItems.GUNDALA_LEGGINGS.get(),
                ModItems.GUNDALA_BOOTS.get());
    }

    private static final class SuitArmorExtensions implements IClientItemExtensions {

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                       EquipmentSlot slot,
                                                       HumanoidModel<?> originalModel) {
            boolean slim = entity instanceof AbstractClientPlayer player
                    && player.getSkin().model() == PlayerSkin.Model.SLIM;
            boolean head = slot == EquipmentSlot.HEAD;
            ModelPart part = Minecraft.getInstance().getEntityModels().bakeLayer(
                    slim ? (head ? SuitArmorModels.SLIM_HEAD : SuitArmorModels.SLIM_BODY)
                            : (head ? SuitArmorModels.WIDE_HEAD : SuitArmorModels.WIDE_BODY));
            return new HumanoidArmorModel<>(part);
        }
    }

    private SuitArmorClient() {
    }
}
