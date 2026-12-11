package id.rzfan.heroes.init;

import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister<Item> REGISTRY =
            DeferredRegister.create(Registries.ITEM, RzfanHeroes.MODID);

    public static final DeferredHolder<Item, ArmorItem> GUNDALA_HELMET = REGISTRY.register("gundala_helmet",
            () -> new ArmorItem(ModArmorMaterials.GUNDALA, ArmorItem.Type.HELMET,
                    new Item.Properties().durability(550)));

    public static final DeferredHolder<Item, ArmorItem> GUNDALA_CHESTPLATE = REGISTRY.register("gundala_chestplate",
            () -> new ArmorItem(ModArmorMaterials.GUNDALA, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().durability(800)));

    public static final DeferredHolder<Item, ArmorItem> GUNDALA_LEGGINGS = REGISTRY.register("gundala_leggings",
            () -> new ArmorItem(ModArmorMaterials.GUNDALA, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().durability(750)));

    public static final DeferredHolder<Item, ArmorItem> GUNDALA_BOOTS = REGISTRY.register("gundala_boots",
            () -> new ArmorItem(ModArmorMaterials.GUNDALA, ArmorItem.Type.BOOTS,
                    new Item.Properties().durability(650)));

    /** Sancaka's conductive coil - the crafting heart of the suit. */
    public static final DeferredHolder<Item, Item> CHARGED_COIL = REGISTRY.register("charged_coil",
            () -> new Item(new Item.Properties()));

    /** Sancaka's notebook - opens the hero detail screen. */
    public static final DeferredHolder<Item, Item> SANCAKA_NOTES = REGISTRY.register("sancaka_notes",
            () -> new id.rzfan.heroes.item.SancakaNotesItem(new Item.Properties().stacksTo(1)));

    /**
     * Creative tab icon only. Registered because a tab icon must be an ItemStack;
     * it is never added to any tab and cannot be obtained in survival.
     */
    public static final DeferredHolder<Item, Item> TAB_ICON = REGISTRY.register("rzfan_heroes_logo",
            () -> new Item(new Item.Properties()));

    private ModItems() {
    }
}
