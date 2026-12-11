package id.rzfan.heroes.init;

import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> REGISTRY =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RzfanHeroes.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTRY.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.rzfanheroes"))
                    .icon(() -> ModItems.TAB_ICON.get().getDefaultInstance())
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GUNDALA_HELMET.get());
                        output.accept(ModItems.GUNDALA_CHESTPLATE.get());
                        output.accept(ModItems.GUNDALA_LEGGINGS.get());
                        output.accept(ModItems.GUNDALA_BOOTS.get());
                        output.accept(ModItems.CHARGED_COIL.get());
                        output.accept(ModItems.SANCAKA_NOTES.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
