package com.mindcontroldog.client.model;

import com.mindcontroldog.MindControlDogMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Custom slim-arm humanoid model for "山东人" (Shandong Person) based on the uploaded portrait:
 * - Standard 64x64 normalized slim-arm UV layout (sampled cleanly from 256x256 HD shandong_person.png).
 * - Adds a sculpted 3D silver-white hair bun at the back of the head.
 * - Driven by HumanoidRenderState (extending SlimCharacterModel) so EntityRenderDispatcher never
 *   redirects it to vanilla AvatarRenderer.
 */
public class ShandongPersonModel extends SlimCharacterModel {
	public static final ModelLayerLocation LAYER_LOCATION =
		new ModelLayerLocation(MindControlDogMod.id("shandong_person"), "main");

	public ShandongPersonModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, true);
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.getChild("head");

		// 3D silver-white hair bun neatly tied at the back of her head (UV mapped to back-of-head silver hair).
		head.addOrReplaceChild(
			"hair_bun",
			CubeListBuilder.create()
				.texOffs(24, 8)
				.addBox(-2.2F, -6.2F, 3.6F, 4.4F, 4.0F, 2.2F, CubeDeformation.NONE),
			PartPose.ZERO
		);

		return LayerDefinition.create(mesh, 64, 64);
	}
}
