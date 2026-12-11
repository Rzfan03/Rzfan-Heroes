package id.rzfan.heroes.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Default keys live in the agreed pool (R F G H V X Z B N M). Every label in the UI is
 * read back from these mappings, so rebinding in Controls updates the HUD automatically.
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModKeyMappings {

    public static final String CATEGORY = "key.categories.rzfanheroes";

    public static final KeyMapping FIST = mapping("fist", GLFW.GLFW_KEY_R);
    public static final KeyMapping HANDS = mapping("hands", GLFW.GLFW_KEY_X);
    public static final KeyMapping STORM = mapping("storm", GLFW.GLFW_KEY_H);

    private static KeyMapping mapping(String name, int key) {
        return new KeyMapping("key.rzfanheroes." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, key, CATEGORY);
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(FIST);
        event.register(HANDS);
        event.register(STORM);
    }

    private ModKeyMappings() {
    }
}
