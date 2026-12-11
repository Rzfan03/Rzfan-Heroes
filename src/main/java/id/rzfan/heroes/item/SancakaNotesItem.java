package id.rzfan.heroes.item;

import id.rzfan.heroes.client.ClientScreens;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Sancaka's notebook. Right-click opens the hero sheet on the client; the server
 * ignores the click so the book never does anything gameplay-wise.
 */
public class SancakaNotesItem extends Item {

    public SancakaNotesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            ClientScreens.openHeroSheet();
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
