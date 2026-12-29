package com.mindcontroldog.client.render;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.entity.GuoJianingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Renderer for "郭嘉宁" (Guo Jianing) using the uploaded 64x64 slim-arm Nino Nakano skin,
 * seated desk animation, and dynamic full-body red (sabotaged) / blue (Gaokao failed) tinting.
 */
public class GuoJianingRenderer extends HumanoidMobRenderer<GuoJianingEntity, GuoJianingRenderState, GuoJianingRenderer.GuoJianingModel> {
	private static final float PLAYER_SCALE = 0.9375F;
	private static final int TINT_RED_SABOTAGED = 0xFFFF3838;
	private static final int TINT_BLUE_FAILED = 0xFF4287FF;
	private static final Identifier GUO_JIANING_TEXTURE =
		MindControlDogMod.id("textures/entity/guo_jianing.png");

	public GuoJianingRenderer(EntityRendererProvider.Context context) {
		super(context, new GuoJianingModel(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
	}

	@Override
	public GuoJianingRenderState createRenderState() {
		return new GuoJianingRenderState();
	}

	@Override
	public void extractRenderState(GuoJianingEntity entity, GuoJianingRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.colorMode = entity.getColorMode();
		state.sittingAtDesk = entity.isSittingAtDesk();
		state.activityState = entity.getActivityState();
		if (state.sittingAtDesk) {
			state.isPassenger = true;
		}
	}

	@Override
	public Vec3 getRenderOffset(GuoJianingRenderState state) {
		Vec3 base = super.getRenderOffset(state);
		if (state.sittingAtDesk) {
			return base.add(0.0D, -0.35D, 0.0D);
		}
		return base;
	}

	@Override
	protected int getModelTint(GuoJianingRenderState state) {
		if (state.colorMode == GuoJianingEntity.COLOR_RED) {
			return TINT_RED_SABOTAGED;
		}
		if (state.colorMode == GuoJianingEntity.COLOR_BLUE) {
			return TINT_BLUE_FAILED;
		}
		return super.getModelTint(state);
	}

	@Override
	protected void scale(GuoJianingRenderState state, PoseStack poseStack) {
		poseStack.scale(PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(GuoJianingEntity entity, HumanoidArm arm) {
		ItemStack stack = entity.getMainArm() == arm ? entity.getMainHandItem() : entity.getOffhandItem();
		if (!stack.isEmpty()) {
			return HumanoidModel.ArmPose.ITEM;
		}
		return super.getArmPose(entity, arm);
	}

	@Override
	public Identifier getTextureLocation(GuoJianingRenderState state) {
		return GUO_JIANING_TEXTURE;
	}

	public static final class GuoJianingModel extends HumanoidModel<GuoJianingRenderState> {
		public final ModelPart leftSleeve;
		public final ModelPart rightSleeve;
		public final ModelPart leftPants;
		public final ModelPart rightPants;
		public final ModelPart jacket;

		public GuoJianingModel(ModelPart root) {
			super(root, RenderTypes::entityTranslucent);
			this.leftSleeve = this.leftArm.getChild("left_sleeve");
			this.rightSleeve = this.rightArm.getChild("right_sleeve");
			this.leftPants = this.leftLeg.getChild("left_pants");
			this.rightPants = this.rightLeg.getChild("right_pants");
			this.jacket = this.body.getChild("jacket");
		}

		@Override
		public void setupAnim(GuoJianingRenderState state) {
			this.hat.visible = true;
			this.jacket.visible = true;
			this.leftSleeve.visible = true;
			this.rightSleeve.visible = true;
			this.leftPants.visible = true;
			this.rightPants.visible = true;
			super.setupAnim(state);

			if (state.sittingAtDesk) {
				float wave = Mth.sin(state.ageInTicks * 0.25F) * 0.08F;
				if (state.activityState == GuoJianingEntity.ACTIVITY_STUDYING) {
					// Writing on the exam paper
					this.rightArm.xRot = -1.05F + wave;
					this.rightArm.yRot = -0.25F;
					this.leftArm.xRot = -0.95F;
					this.leftArm.yRot = 0.25F;
				} else if (state.activityState == GuoJianingEntity.ACTIVITY_WATCHING_NSFW) {
					// Hands on keyboard / mouse watching the monitor
					this.rightArm.xRot = -0.95F + wave * 0.6F;
					this.leftArm.xRot = -0.95F - wave * 0.6F;
				}
			}
		}

		@Override
		public void translateToHand(GuoJianingRenderState state, HumanoidArm arm, PoseStack poseStack) {
			this.root().translateAndRotate(poseStack);
			ModelPart armPart = this.getArm(arm);
			float slimOffset = 0.5F * (arm == HumanoidArm.RIGHT ? 1 : -1);
			armPart.x += slimOffset;
			armPart.translateAndRotate(poseStack);
			armPart.x -= slimOffset;
		}
	}
}
