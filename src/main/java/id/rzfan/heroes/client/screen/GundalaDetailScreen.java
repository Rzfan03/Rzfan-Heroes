package id.rzfan.heroes.client.screen;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.client.key.ModKeyMappings;
import id.rzfan.heroes.client.style.StormUi;
import id.rzfan.heroes.client.style.StormWidgets;
import id.rzfan.heroes.config.ClientConfig;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.init.ModItems;
import id.rzfan.heroes.network.HeroClientState;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;

/**
 * Stormforge hero sheet. Opened from "Sancaka's Notes"; reads live equipment and the
 * synced Daya snapshot. Built entirely from owo components.
 */
public class GundalaDetailScreen extends BaseOwoScreen<FlowLayout> {

    private static final ResourceLocation EMBLEM = RzfanHeroes.id("textures/gui/gundala_emblem.png");
    private static final ResourceLocation LOGO = RzfanHeroes.id("textures/gui/mod_logo.png");

    public GundalaDetailScreen() {
        super(Component.translatable("screen.rzfanheroes.title"));
    }

    @Override
    protected OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, Containers::verticalFlow);
    }

    @Override
    protected void build(FlowLayout root) {
        root.surface((context, parent) -> context.fill(parent.x(), parent.y(),
                parent.x() + parent.width(), parent.y() + parent.height(), StormUi.BACKDROP));
        root.padding(Insets.of(10));
        root.gap(8);

        root.child(header());

        FlowLayout body = Containers.horizontalFlow(Sizing.fill(100), Sizing.fill(100));
        body.gap(8);
        body.child(rail());
        body.child(skills());
        root.child(body);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, StormUi.BACKDROP);
    }

    // ---------------------------------------------------------------- header

    private FlowLayout header() {
        FlowLayout header = Containers.horizontalFlow(Sizing.fill(100), Sizing.fixed(24));
        header.gap(8);
        header.verticalAlignment(VerticalAlignment.CENTER);

        header.child(Components.texture(LOGO, 0, 0, 64, 64, 64, 64)
                .sizing(Sizing.fixed(22), Sizing.fixed(22)));
        header.child(Components.label(Component.translatable("screen.rzfanheroes.title"))
                .color(Color.ofArgb(StormUi.BOLT))
                .shadow(false));
        header.child(Components.label(Component.translatable("screen.rzfanheroes.subtitle"))
                .color(Color.ofArgb(StormUi.MUTED))
                .shadow(false));
        header.child(Components.box(Sizing.expand(), Sizing.fixed(1)));
        header.child(StormWidgets.button(Component.translatable("screen.rzfanheroes.hud"),
                this::togglePanel, 78));
        header.child(StormWidgets.button(Component.translatable("screen.rzfanheroes.close"),
                this::onClose, 54));
        return header;
    }

    private void togglePanel() {
        ClientConfig.SHOW_SKILL_PANEL.set(!ClientConfig.showSkillPanel());
        ClientConfig.SHOW_PASSIVES.set(ClientConfig.showSkillPanel());
        if (ClientConfig.SPEC.isLoaded()) {
            ClientConfig.SPEC.save();
        }
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new GundalaDetailScreen());
    }

    // ------------------------------------------------------------------ rail

    private FlowLayout rail() {
        FlowLayout rail = Containers.verticalFlow(Sizing.fixed(186), Sizing.fill(100));
        rail.surface(StormWidgets.panel());
        rail.padding(Insets.of(8));
        rail.gap(5);
        rail.horizontalAlignment(HorizontalAlignment.CENTER);

        rail.child(Components.texture(LOGO, 0, 0, 64, 64, 64, 64)
                .sizing(Sizing.fixed(74), Sizing.fixed(74)));
        rail.child(Components.label(Component.translatable("hud.rzfanheroes.hero"))
                .color(Color.ofArgb(StormUi.BOLT))
                .shadow(false));

        HeroClientState.Snapshot snapshot = snapshot();
        float daya = snapshot == null ? 0.0F : snapshot.daya();
        rail.child(new PowerBarComponent(daya));
        rail.child(Components.texture(EMBLEM, 0, 0, 64, 32, 64, 32)
                .sizing(Sizing.fixed(92), Sizing.fixed(46)));

        rail.child(sectionLabel("screen.rzfanheroes.set"));
        rail.child(check("screen.rzfanheroes.part.helmet", EquipmentSlot.HEAD, ModItems.GUNDALA_HELMET.get()));
        rail.child(check("screen.rzfanheroes.part.chest", EquipmentSlot.CHEST, ModItems.GUNDALA_CHESTPLATE.get()));
        rail.child(check("screen.rzfanheroes.part.legs", EquipmentSlot.LEGS, ModItems.GUNDALA_LEGGINGS.get()));
        rail.child(check("screen.rzfanheroes.part.feet", EquipmentSlot.FEET, ModItems.GUNDALA_BOOTS.get()));

        rail.child(Components.box(Sizing.fixed(1), Sizing.expand()));
        rail.child(Components.label(Component.translatable("screen.rzfanheroes.hud_state")
                        .append(" " + (ClientConfig.showSkillPanel() ? "ON" : "OFF")))
                .color(Color.ofArgb(StormUi.MUTED))
                .shadow(false));
        return rail;
    }

    private FlowLayout check(String key, EquipmentSlot slot, Item item) {
        var player = Minecraft.getInstance().player;
        boolean worn = player != null && player.getItemBySlot(slot).is(item);
        FlowLayout row = Containers.horizontalFlow(Sizing.fill(100), Sizing.content());
        row.gap(4);
        row.child(Components.label(Component.translatable(key))
                .color(Color.ofArgb(worn ? StormUi.TEXT : StormUi.MUTED))
                .shadow(false));
        row.child(Components.box(Sizing.expand(), Sizing.fixed(1)));
        row.child(Components.label(Component.literal(worn ? "\u2713" : "\u2715"))
                .color(Color.ofArgb(worn ? 0xFF8CF0B0 : StormUi.DANGER))
                .shadow(false));
        return row;
    }

    private FlowLayout sectionLabel(String key) {
        FlowLayout row = Containers.horizontalFlow(Sizing.fill(100), Sizing.content());
        row.child(Components.label(Component.translatable(key))
                .color(Color.ofArgb(StormUi.CYAN))
                .shadow(false));
        return row;
    }

    // ----------------------------------------------------------------- cards

    private FlowLayout skills() {
        FlowLayout content = Containers.verticalFlow(Sizing.fill(100), Sizing.content());
        content.gap(6);

        content.child(sectionLabel("screen.rzfanheroes.actives"));
        for (int ability = 0; ability < GundalaPowers.KEYS.length; ability++) {
            content.child(activeCard(ability));
        }
        content.child(sectionLabel("hud.rzfanheroes.passive"));
        content.child(passiveCard("hud.rzfanheroes.passive.absorb"));
        content.child(passiveCard("hud.rzfanheroes.passive.fall"));
        content.child(passiveCard("hud.rzfanheroes.passive.fatal"));

        FlowLayout scroll = Containers.verticalFlow(Sizing.fill(100), Sizing.fill(100));
        scroll.child(Containers.verticalScroll(Sizing.fill(100), Sizing.fill(100), content));
        return scroll;
    }

    private FlowLayout activeCard(int ability) {
        HeroClientState.Snapshot snapshot = snapshot();
        float daya = snapshot == null ? 0.0F : snapshot.daya();
        boolean unlocked = daya + 1.0E-4F >= GundalaPowers.minDaya(ability);

        FlowLayout card = Containers.verticalFlow(Sizing.fill(100), Sizing.content());
        card.surface(StormWidgets.card());
        card.padding(Insets.of(7));
        card.gap(3);

        FlowLayout top = Containers.horizontalFlow(Sizing.fill(100), Sizing.content());
        top.gap(6);
        top.verticalAlignment(VerticalAlignment.CENTER);
        top.child(Components.texture(EMBLEM, 0, 0, 64, 32, 64, 32)
                .sizing(Sizing.fixed(34), Sizing.fixed(17)));
        top.child(Components.label(Component.translatable(
                        "hud.rzfanheroes.skill." + GundalaPowers.KEYS[ability]))
                .color(Color.ofArgb(unlocked ? StormUi.TEXT : StormUi.MUTED))
                .shadow(false));
        top.child(Components.box(Sizing.expand(), Sizing.fixed(1)));
        top.child(Components.label(keycap(ability)).color(Color.ofArgb(StormUi.CYAN)).shadow(false));
        card.child(top);

        Component meta = Component.translatable("screen.rzfanheroes.meta",
                (int) GundalaPowers.cost(ability),
                String.format(Locale.ROOT, "%.1f", GundalaPowers.cooldownTicks(ability) / 20.0D));
        card.child(Components.label(meta)
                .color(Color.ofArgb(unlocked ? 0xFFA9BBD4 : StormUi.DANGER))
                .shadow(false));
        card.child(Components.label(Component.translatable(
                        "screen.rzfanheroes.desc." + GundalaPowers.KEYS[ability]))
                .color(Color.ofArgb(StormUi.MUTED))
                .maxWidth(520)
                .shadow(false));
        return card;
    }

    private FlowLayout passiveCard(String key) {
        FlowLayout card = Containers.verticalFlow(Sizing.fill(100), Sizing.content());
        card.surface(StormWidgets.card());
        card.padding(Insets.of(7));
        card.gap(2);
        card.child(Components.label(Component.translatable(key))
                .color(Color.ofArgb(0xFFC7D6E8))
                .shadow(false));
        card.child(Components.label(Component.translatable(key + ".desc"))
                .color(Color.ofArgb(StormUi.MUTED))
                .maxWidth(520)
                .shadow(false));
        return card;
    }

    private Component keycap(int ability) {
        Component label = switch (ability) {
            case 0 -> ModKeyMappings.FIST.getTranslatedKeyMessage();
            case 1 -> ModKeyMappings.HANDS.getTranslatedKeyMessage();
            default -> ModKeyMappings.STORM.getTranslatedKeyMessage();
        };
        return Component.literal("[" + label.getString() + "]");
    }

    private HeroClientState.Snapshot snapshot() {
        var player = Minecraft.getInstance().player;
        return player == null ? null : HeroClientState.get(player.getId());
    }
}
