package id.rzfan.heroes.client.armor;

import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.builders.PartPose;

/**
 * Armor geometry shared by every hero suit in this mod.
 *
 * <p>Two variants follow the wearer's player model: wide arms are 4px, slim arms
 * are 3px (head, body and legs are identical between the two player models, so
 * only the arm cubes differ). The deformation matches a skin's outer layer
 * (0.25) instead of vanilla armor's bulky 0.5/1.0, so a suit built from skin
 * texels sits on the body exactly like the skin layer it was cut from.</p>
 *
 * <p>UVs reuse the standard 64x32 armor layout, so any suit atlas built for
 * vanilla armor works unchanged on both variants.</p>
 */
public final class SuitArmorModels {

    public static final ModelLayerLocation WIDE =
            new ModelLayerLocation(RzfanHeroes.id("armor_wide"), "main");
    public static final ModelLayerLocation SLIM =
            new ModelLayerLocation(RzfanHeroes.id("armor_slim"), "main");

    private static final CubeDeformation SKIN_DEFORMATION = new CubeDeformation(0.25F);

    public static LayerDefinition createWide() {
        return LayerDefinition.create(HumanoidModel.createMesh(SKIN_DEFORMATION, 0.0F), 64, 32);
    }

    public static LayerDefinition createSlim() {
        MeshDefinition mesh = HumanoidModel.createMesh(SKIN_DEFORMATION, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Slim player arms: 3 wide, 4 deep, pivots 0.5 lower -- the same boxes
        // PlayerModel uses for its slim mesh, but on the armor texture offsets.
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, SKIN_DEFORMATION),
                PartPose.offset(-5.0F, 2.5F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .mirror()
                        .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, SKIN_DEFORMATION),
                PartPose.offset(5.0F, 2.5F, 0.0F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    private SuitArmorModels() {
    }
}
