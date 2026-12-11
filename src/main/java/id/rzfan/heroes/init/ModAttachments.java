package id.rzfan.heroes.init;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.hero.HeroData;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RzfanHeroes.MODID);

    public static final Supplier<AttachmentType<HeroData>> HERO = REGISTRY.register("hero",
            () -> AttachmentType.builder(HeroData::new)
                    .serialize(HeroData.CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
    }
}
