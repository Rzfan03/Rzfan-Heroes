package id.rzfan.heroes;

import com.mojang.logging.LogUtils;
import id.rzfan.heroes.config.ClientConfig;
import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.init.ModArmorMaterials;
import id.rzfan.heroes.init.ModAttachments;
import id.rzfan.heroes.init.ModCreativeTabs;
import id.rzfan.heroes.init.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Rzfan's Heroes - a fan-made superhero mod.
 *
 * <p>The hero suit is ordinary armor that anyone may wear. Hero powers only come
 * from Daya (charge), and Daya only comes from being struck by lightning.</p>
 */
@Mod(RzfanHeroes.MODID)
public final class RzfanHeroes {

    public static final String MODID = "rzfanheroes";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RzfanHeroes(IEventBus modBus, ModContainer container) {
        ModArmorMaterials.REGISTRY.register(modBus);
        ModItems.REGISTRY.register(modBus);
        ModCreativeTabs.REGISTRY.register(modBus);
        ModAttachments.REGISTRY.register(modBus);

        container.registerConfig(ModConfig.Type.COMMON, HeroesConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
