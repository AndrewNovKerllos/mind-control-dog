package com.mindcontroldog.client.render;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.client.model.MindControlDogModel;
import com.mindcontroldog.entity.MindControlDogEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/**
 * Emissive translucent render layer for the Mind Control Dog's glowing cyan holographic headgear,
 * temple emitter strips, and glowing LED collar studs. Switches to alert-accented glow when locked
 * onto an attack target.
 */
public class MindControlDogGlowLayer extends RenderLayer<MindControlDogRenderState, MindControlDogModel> {
	private static final Identifier GLOW_NORMAL_TEXTURE =
		MindControlDogMod.id("textures/entity/mind_control_dog_glow.png");
	private static final Identifier GLOW_ALERT_TEXTURE =
		MindControlDogMod.id("textures/entity/mind_control_dog_glow_alert.png");

	public MindControlDogGlowLayer(RenderLayerParent<MindControlDogRenderState, MindControlDogModel> parent) {
		super(parent);
	}

	@Override
	public void submit(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		int packedLight,
		MindControlDogRenderState state,
		float yRot,
		float xRot
	) {
		if (state.isInvisible) {
			return;
		}

		boolean attacking = state.controlState == MindControlDogEntity.STATE_ATTACKING;
		boolean following = state.controlState == MindControlDogEntity.STATE_FOLLOWING;
		Identifier glowTexture = attacking ? GLOW_ALERT_TEXTURE : GLOW_NORMAL_TEXTURE;
		RenderType renderType = RenderTypes.entityTranslucentEmissive(glowTexture);

		// Smooth neon pulse on the hologram overlay
		float pulseSpeed = attacking ? 0.35F : (following ? 0.20F : 0.10F);
		float pulseMin = attacking ? 0.88F : (following ? 0.84F : 0.78F);
		float alphaFactor = pulseMin + (1.0F - pulseMin) * (0.5F + 0.5F * Mth.sin(state.ageInTicks * pulseSpeed));
		int tintArgb = ARGB.color(Math.round(alphaFactor * 255.0F), 255, 255, 255);

		collector.order(1).submitModel(
			this.getParentModel(),
			state,
			poseStack,
			renderType,
			LightCoordsUtil.FULL_BRIGHT,
			OverlayTexture.NO_OVERLAY,
			tintArgb,
			null,
			state.outlineColor
		);
	}
}
