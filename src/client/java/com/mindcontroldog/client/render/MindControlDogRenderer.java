package com.mindcontroldog.client.render;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.client.model.MindControlDogModel;
import com.mindcontroldog.entity.MindControlDogEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class MindControlDogRenderer extends MobRenderer<MindControlDogEntity, MindControlDogRenderState, MindControlDogModel> {
	private static final Identifier[] COAT_TEXTURES = new Identifier[] {
		MindControlDogMod.id("textures/entity/mind_control_dog_0.png"),
		MindControlDogMod.id("textures/entity/mind_control_dog_1.png"),
		MindControlDogMod.id("textures/entity/mind_control_dog_2.png")
	};

	public MindControlDogRenderer(EntityRendererProvider.Context context) {
		super(context, new MindControlDogModel(context.bakeLayer(MindControlDogModel.LAYER_LOCATION)), 0.5F);
		this.addLayer(new MindControlDogGlowLayer(this));
	}

	@Override
	public MindControlDogRenderState createRenderState() {
		return new MindControlDogRenderState();
	}

	@Override
	public void extractRenderState(MindControlDogEntity entity, MindControlDogRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.coatVariant = entity.getCoatVariant();
		state.controlState = entity.getControlState();
		int biteTicks = entity.getBiteTicks();
		state.biteProgress = biteTicks > 0 ? Math.clamp((biteTicks - partialTick) / 8.0F, 0.0F, 1.0F) : 0.0F;
	}

	@Override
	public Identifier getTextureLocation(MindControlDogRenderState state) {
		int idx = Math.clamp(state.coatVariant, 0, COAT_TEXTURES.length - 1);
		return COAT_TEXTURES[idx];
	}
}
