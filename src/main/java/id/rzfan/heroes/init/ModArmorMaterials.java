package id.rzfan.heroes.init;

import id.rzfan.heroes.RzfanHeroes;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModArmorMaterials {

    public static final DeferredRegister<ArmorMaterial> REGISTRY =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, RzfanHeroes.MODID);

    /**
     * Gundala suit material. Strong enough for a hero, still a normal armor material:
     * wearing it gives defense and durability, nothing else.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GUNDALA = REGISTRY.register("gundala", () -> {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 3);
        defense.put(ArmorItem.Type.LEGGINGS, 6);
        defense.put(ArmorItem.Type.CHESTPLATE, 8);
        defense.put(ArmorItem.Type.HELMET, 3);

        return new ArmorMaterial(
                defense,
                18,
                SoundEvents.ARMOR_EQUIP_DIAMOND,
                () -> Ingredient.of(Items.COPPER_INGOT),
                List.of(new ArmorMaterial.Layer(RzfanHeroes.id("gundala"))),
                2.0F,
                0.05F
        );
    });

    private ModArmorMaterials() {
    }
}
