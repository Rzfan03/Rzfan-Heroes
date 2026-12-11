package id.rzfan.heroes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Lazily loaded bridge so common code can open a client screen without classloading it on servers. */
public final class ClientScreens {

    public static void openHeroSheet() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen current = minecraft.screen;
        if (current != null) {
            return;
        }
        minecraft.setScreen(new id.rzfan.heroes.client.screen.GundalaDetailScreen());
    }

    private ClientScreens() {
    }
}
