package id.rzfan.heroes.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.network.HeroClientState;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * World-space lightning: crackling arcs around the hands, a short full-body blanket
 * right after a strike, and the two-handed beam. Drawn as camera-facing ribbons with
 * the vanilla lightning render type so it glows in the world instead of on the HUD.
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID, value = Dist.CLIENT)
public final class GundalaVfx {

    private static final int BODY_FLASH_TICKS = 20;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        VertexConsumer consumer = minecraft.renderBuffers().bufferSource().getBuffer(RenderType.lightning());

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        PoseStack.Pose pose = poseStack.last();

        long gameTime = minecraft.level.getGameTime();
        boolean drew = false;

        for (Player player : minecraft.level.players()) {
            HeroClientState.Snapshot snapshot = HeroClientState.get(player.getId());
            if (snapshot == null || !snapshot.fullSet()) {
                continue;
            }
            Vec3 position = player.getPosition(partialTick);
            Vec3 look = player.getViewVector(partialTick);
            Vec3 eye = player.getEyePosition(partialTick);
            Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (right.lengthSqr() < 1.0E-4D) {
                right = new Vec3(1.0D, 0.0D, 0.0D);
            }
            right = right.normalize();

            Vec3 handBase = eye.add(look.scale(0.18D)).add(0.0D, -0.42D, 0.0D);
            Vec3 rightHand = handBase.add(right.scale(0.30D));
            Vec3 leftHand = handBase.subtract(right.scale(0.30D));

            int seed = player.getId() * 31 + (int) (gameTime / 2L);
            Random random = new Random(seed);
            float charge = snapshot.charge();

            // ---- hand arcs: always faintly crackling when there is Daya
            if (charge > 0.02F) {
                float alpha = 0.25F + 0.55F * charge;
                handArcs(consumer, pose, rightHand, random, alpha);
                handArcs(consumer, pose, leftHand, random, alpha);
                drew = true;

                // filament between the two hands, brighter as Daya builds
                if (charge > 0.35F) {
                    arc(consumer, pose, rightHand, leftHand, 0.018F, 7, random,
                            0.30F + 0.45F * charge, true);
                }
            }

            // ---- Lightning Fist: a short arc punching out of the right hand
            if (snapshot.castAbility() == GundalaPowers.FIST && gameTime < snapshot.castUntil()) {
                Vec3 fistTip = rightHand.add(look.scale(1.7D)).add(0.0D, -0.04D, 0.0D);
                arc(consumer, pose, rightHand, fistTip, 0.055F, 6, random, 0.95F, true);
                arc(consumer, pose, rightHand, fistTip, 0.022F, 6, random, 0.85F, false);
                drew = true;
            }

            // ---- two-handed beam during the Sambaran Dua Tangan cast
            if (snapshot.castAbility() == GundalaPowers.HANDS && gameTime < snapshot.castUntil()) {
                Vec3 aim = eye.add(look.scale(14.0D));
                float wave = 0.5F + 0.5F * (float) Math.sin(gameTime * 0.9D);
                arc(consumer, pose, rightHand, aim, 0.075F + 0.02F * wave, 16, random, 0.95F, true);
                arc(consumer, pose, leftHand, aim, 0.075F + 0.02F * wave, 16, random, 0.95F, true);
                arc(consumer, pose, rightHand, aim, 0.03F, 16, random, 0.8F, false);
                drew = true;
            }

            // ---- full-body blanket for ~1s after being struck
            long sinceStrike = gameTime - snapshot.strikeAt();
            if (sinceStrike >= 0L && sinceStrike <= BODY_FLASH_TICKS) {
                float progress = 1.0F - sinceStrike / (float) BODY_FLASH_TICKS;
                Random bodyRandom = new Random(player.getId() * 977L + gameTime);
                for (int i = 0; i < 5; i++) {
                    Vec3 from = bodyPoint(position, player, bodyRandom);
                    Vec3 to = bodyPoint(position, player, bodyRandom);
                    if (from.distanceToSqr(to) > 0.55D * 0.55D) {
                        to = from.add(to.subtract(from).normalize().scale(0.5D));
                    }
                    arc(consumer, pose, from, to, 0.012F + 0.006F * progress, 5, bodyRandom,
                            0.55F * progress + 0.35F, true);
                }
                drew = true;
            }
        }

        poseStack.popPose();
        if (drew) {
            minecraft.renderBuffers().bufferSource().endBatch(RenderType.lightning());
        }
    }

    private static Vec3 bodyPoint(Vec3 base, Player player, Random random) {
        double height = player.getBbHeight();
        return base.add(
                (random.nextDouble() - 0.5D) * (player.getBbWidth() + 0.10D),
                0.15D + random.nextDouble() * (height - 0.30D),
                (random.nextDouble() - 0.5D) * (player.getBbWidth() + 0.10D));
    }

    private static void handArcs(VertexConsumer consumer, PoseStack.Pose pose, Vec3 hand,
                                 Random random, float alpha) {
        for (int i = 0; i < 3; i++) {
            Vec3 target = hand.add(
                    (random.nextDouble() - 0.5D) * 0.34D,
                    (random.nextDouble() - 0.5D) * 0.30D,
                    (random.nextDouble() - 0.5D) * 0.34D);
            arc(consumer, pose, hand, target, 0.010F, 4, random, alpha, i == 0);
        }
    }

    /**
     * Jagged lightning arc from {@code from} to {@code to}. Each segment is a crossed
     * pair of ribbons so it reads from any camera angle.
     */
    private static void arc(VertexConsumer consumer, PoseStack.Pose pose, Vec3 from, Vec3 to,
                            float width, int segments, Random random, float alpha, boolean gold) {
        float[] color = gold
                ? new float[]{1.0F, 0.90F, 0.45F}
                : new float[]{0.62F, 0.88F, 1.0F};
        Vec3 previous = from;
        for (int i = 1; i <= segments; i++) {
            float t = i / (float) segments;
            Vec3 point = from.lerp(to, t);
            if (i < segments) {
                double spread = 0.06D + 0.10D * Math.sin(t * Math.PI);
                point = point.add(
                        (random.nextDouble() - 0.5D) * spread,
                        (random.nextDouble() - 0.5D) * spread,
                        (random.nextDouble() - 0.5D) * spread);
            }
            Vec3 direction = point.subtract(previous);
            double length = direction.length();
            if (length < 1.0E-5D) {
                previous = point;
                continue;
            }
            Vec3 dir = direction.scale(1.0D / length);
            Vec3 perpA = dir.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (perpA.lengthSqr() < 1.0E-4D) {
                perpA = new Vec3(1.0D, 0.0D, 0.0D);
            }
            perpA = perpA.normalize();
            Vec3 perpB = dir.cross(perpA).normalize();
            float w = width * (1.0F - 0.35F * t);

            ribbon(consumer, pose, previous, point, perpA, w, color, alpha);
            ribbon(consumer, pose, previous, point, perpB, w * 0.65F, color, alpha * 0.8F);
            previous = point;
        }
    }

    private static void ribbon(VertexConsumer consumer, PoseStack.Pose pose, Vec3 from, Vec3 to,
                               Vec3 perp, float halfWidth, float[] color, float alpha) {
        Vec3 offset = perp.scale(halfWidth);
        Vec3 a = from.subtract(offset);
        Vec3 b = from.add(offset);
        Vec3 c = to.add(offset);
        Vec3 d = to.subtract(offset);
        quad(consumer, pose, a, b, c, d, color, alpha);
        // reversed winding so the ribbon is visible from both sides
        quad(consumer, pose, d, c, b, a, color, alpha);
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose,
                             Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] color, float alpha) {
        consumer.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(color[0], color[1], color[2], alpha);
        consumer.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(color[0], color[1], color[2], alpha);
        consumer.addVertex(pose, (float) c.x, (float) c.y, (float) c.z).setColor(color[0], color[1], color[2], alpha);
        consumer.addVertex(pose, (float) d.x, (float) d.y, (float) d.z).setColor(color[0], color[1], color[2], alpha);
    }

    private GundalaVfx() {
    }
}
