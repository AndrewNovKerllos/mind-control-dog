package com.mindcontroldog.client.render;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.client.model.ShandongPersonModel;
import com.mindcontroldog.entity.ShandongPersonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * Renderer for "山东人" (Shandong Person) using ShandongPersonModel + HumanoidRenderState
 * and the 256x256 portrait-mapped shandong_person.png texture.
 */
public class ShandongPersonRenderer extends HumanoidMobRenderer<ShandongPersonEntity, HumanoidRenderState, ShandongPersonModel> {
	private static final float CHARACTER_SCALE = 0.9375F;
	private static final Identifier SHANDONG_PERSON_TEXTURE =
		MindControlDogMod.id("textures/entity/shandong_person.png");

	public ShandongPersonRenderer(EntityRendererProvider.Context context) {
		super(context, new ShandongPersonModel(context.bakeLayer(ShandongPersonModel.LAYER_LOCATION)), 0.5F);
	}

	@Override
	public HumanoidRenderState createRenderState() {
		return new HumanoidRenderState();
	}

	@Override
	protected void scale(HumanoidRenderState state, PoseStack poseStack) {
		poseStack.scale(CHARACTER_SCALE, CHARACTER_SCALE, CHARACTER_SCALE);
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(ShandongPersonEntity entity, HumanoidArm arm) {
		ItemStack stack = entity.getMainArm() == arm ? entity.getMainHandItem() : entity.getOffhandItem();
		if (!stack.isEmpty()) {
			return HumanoidModel.ArmPose.ITEM;
		}
		return super.getArmPose(entity, arm);
	}

	@Override
	public Identifier getTextureLocation(HumanoidRenderState state) {
		return SHANDONG_PERSON_TEXTURE;
	}
}
