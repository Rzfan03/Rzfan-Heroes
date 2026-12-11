package id.rzfan.heroes.hero;

import id.rzfan.heroes.init.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class HeroUtil {

    /** True when all four Gundala pieces are worn. Decides hero identity, not power. */
    public static boolean isFullSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GUNDALA_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.GUNDALA_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.GUNDALA_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GUNDALA_BOOTS.get());
    }

    /** True when the slot is one of the four suit slots. */
    public static boolean isSuitSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    /** Hostile mobs only: never players, villagers or tamed pets. */
    public static boolean isValidTarget(LivingEntity candidate) {
        if (!(candidate instanceof Mob mob) || !(mob instanceof Enemy)) {
            return false;
        }
        return candidate.isAlive() && !(candidate instanceof Player);
    }

    private HeroUtil() {
    }
}
