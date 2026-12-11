package id.rzfan.heroes.client.armor;

import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;

/**
 * Armor geometry shared by every hero suit in this mod.
 *
 * <p>Two axes of variation, both following the wearer:</p>
 * <ul>
 *   <li><b>Wide vs slim</b> — the player's model type. Only the arms differ
 *       (4px wide vs 3px); head, body and legs are identical, so only the arm
 *       cubes change between variants.</li>
 *   <li><b>Slot fit</b> — the suit must sit just proud of the player's own skin
 *       outer layer, otherwise the coincident surfaces lose the depth test and
 *       the suit disappears under the skin (jacket/sleeves/pants inflate 0.25,
 *       hat 0.5). Body pieces therefore inflate 0.5 and the helmet 0.75: a
 *       clear 0.25 step above the skin layer, still slimmer than vanilla
 *       armor's 0.5 inner / 1.0 outer.</li>
 * </ul>
 *
 * <p>UVs reuse the standard 64x32 armor layout, so any suit atlas built for
 * vanilla armor works unchanged on every variant.</p>
 */
public final class SuitArmorModels {

    public static final ModelLayerLocation WIDE_BODY =
            new ModelLayerLocation(RzfanHeroes.id("armor_wide_body"), "main");
    public static final ModelLayerLocation WIDE_HEAD =
            new ModelLayerLocation(RzfanHeroes.id("armor_wide_head"), "main");
    public static final ModelLayerLocation SLIM_BODY =
            new ModelLayerLocation(RzfanHeroes.id("armor_slim_body"), "main");
    public static final ModelLayerLocation SLIM_HEAD =
            new ModelLayerLocation(RzfanHeroes.id("armor_slim_head"), "main");

    /** Inflate for body/limb pieces: 0.25 above the skin jacket layer. */
    public static final float BODY_DEFORMATION = 0.5F;
    /** Inflate for the helmet: 0.25 above the skin hat layer. */
    public static final float HEAD_DEFORMATION = 0.75F;

    public static LayerDefinition createWide(float deformation) {
        return LayerDefinition.create(
                HumanoidModel.createMesh(new CubeDeformation(deformation), 0.0F), 64, 32);
    }

    public static LayerDefinition createSlim(float deformation) {
        CubeDeformation def = new CubeDeformation(deformation);
        MeshDefinition mesh = HumanoidModel.createMesh(def, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Slim player arms: 3 wide, 4 deep, pivots 0.5 lower -- the same boxes
        // PlayerModel uses for its slim mesh, but on the armor texture offsets.
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, def),
                PartPose.offset(-5.0F, 2.5F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .mirror()
                        .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, def),
                PartPose.offset(5.0F, 2.5F, 0.0F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    private SuitArmorModels() {
    }
}
