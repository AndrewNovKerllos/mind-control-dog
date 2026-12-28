package com.mindcontroldog.client.render;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.client.model.SlimCharacterModel;
import com.mindcontroldog.entity.ZhangChenyuEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * Renderer for "张宸宇" (Zhang Chenyu) using SlimCharacterModel + HumanoidRenderState so
 * EntityRenderDispatcher always routes rendering through this renderer and loads zhang_chenyu.png.
 */
public class ZhangChenyuRenderer extends HumanoidMobRenderer<ZhangChenyuEntity, HumanoidRenderState, SlimCharacterModel> {
	private static final float PLAYER_SCALE = 0.9375F;
	private static final Identifier ZHANG_CHENYU_TEXTURE =
		MindControlDogMod.id("textures/entity/zhang_chenyu.png");

	public ZhangChenyuRenderer(EntityRendererProvider.Context context) {
		super(context, new SlimCharacterModel(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
	}

	@Override
	public HumanoidRenderState createRenderState() {
		return new HumanoidRenderState();
	}

	@Override
	protected void scale(HumanoidRenderState state, PoseStack poseStack) {
		poseStack.scale(PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(ZhangChenyuEntity entity, HumanoidArm arm) {
		ItemStack stack = entity.getMainArm() == arm ? entity.getMainHandItem() : entity.getOffhandItem();
		if (!stack.isEmpty()) {
			return HumanoidModel.ArmPose.ITEM;
		}
		return super.getArmPose(entity, arm);
	}

	@Override
	public Identifier getTextureLocation(HumanoidRenderState state) {
		return ZHANG_CHENYU_TEXTURE;
	}
}
