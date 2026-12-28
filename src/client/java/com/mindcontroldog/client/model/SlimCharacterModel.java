package com.mindcontroldog.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Slim-arm (3px Alex layout) 64x64 player-skin model driven by HumanoidRenderState rather than
 * AvatarRenderState.
 *
 * In MC 26.4.1, EntityRenderDispatcher#getRenderer(EntityRenderState) intercepts any
 * AvatarRenderState and routes it to vanilla AvatarRenderer (which draws DefaultPlayerSkin),
 * bypassing custom EntityRenderer#getTextureLocation implementations. Using HumanoidRenderState
 * with ModelLayers.PLAYER_SLIM preserves exact 64x64 slim-arm player geometry and all outer skin
 * layers while guaranteeing our custom entity textures are rendered.
 */
public class SlimCharacterModel extends HumanoidModel<HumanoidRenderState> {
	public final ModelPart leftSleeve;
	public final ModelPart rightSleeve;
	public final ModelPart leftPants;
	public final ModelPart rightPants;
	public final ModelPart jacket;

	public SlimCharacterModel(ModelPart root) {
		super(root, RenderTypes::entityTranslucent);
		this.leftSleeve = this.leftArm.getChild("left_sleeve");
		this.rightSleeve = this.rightArm.getChild("right_sleeve");
		this.leftPants = this.leftLeg.getChild("left_pants");
		this.rightPants = this.rightLeg.getChild("right_pants");
		this.jacket = this.body.getChild("jacket");
	}

	@Override
	public void setupAnim(HumanoidRenderState state) {
		this.hat.visible = true;
		this.jacket.visible = true;
		this.leftSleeve.visible = true;
		this.rightSleeve.visible = true;
		this.leftPants.visible = true;
		this.rightPants.visible = true;
		super.setupAnim(state);
	}

	@Override
	public void translateToHand(HumanoidRenderState state, HumanoidArm arm, PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		ModelPart armPart = this.getArm(arm);
		float slimOffset = 0.5F * (arm == HumanoidArm.RIGHT ? 1 : -1);
		armPart.x += slimOffset;
		armPart.translateAndRotate(poseStack);
		armPart.x -= slimOffset;
	}
}
