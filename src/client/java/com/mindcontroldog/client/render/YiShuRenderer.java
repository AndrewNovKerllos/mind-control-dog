package com.mindcontroldog.client.render;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.client.model.YiShuModel;
import com.mindcontroldog.entity.YiShuEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class YiShuRenderer extends MobRenderer<YiShuEntity, YiShuModel.State, YiShuModel> {
	private static final Identifier TEXTURE = MindControlDogMod.id("textures/entity/grin_marmot.png");

	public YiShuRenderer(EntityRendererProvider.Context context) {
		super(context, new YiShuModel(), 0.45F);
		this.addLayer(new YiShuMeshLayer(this));
	}

	@Override
	public YiShuModel.State createRenderState() {
		return new YiShuModel.State();
	}

	@Override
	public Identifier getTextureLocation(YiShuModel.State state) {
		return TEXTURE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(YiShuEntity entity, float partialTick) {
		return super.getBoundingBoxForCulling(entity, partialTick).inflate(0.6D, 0.4D, 0.6D);
	}

	@Override
	@Nullable
	protected RenderType getRenderType(YiShuModel.State state, boolean bodyVisible, boolean translucent, boolean glowing) {
		if (translucent) {
			return RenderTypes.entityTranslucent(this.getTextureLocation(state));
		}
		return super.getRenderType(state, bodyVisible, translucent, glowing);
	}

	@Override
	public void extractRenderState(YiShuEntity entity, YiShuModel.State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.clip = entity.getShowClipName();
		state.clipSeconds = Math.max(0.0F, (entity.getShowElapsedTicks() + partialTick) * 0.05F);
		state.air = !entity.onGround();
	}

	private final class YiShuMeshLayer extends RenderLayer<YiShuModel.State, YiShuModel> {
		YiShuMeshLayer(YiShuRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			YiShuModel.State state,
			float yRot,
			float xRot
		) {
			boolean bodyVisible = YiShuRenderer.this.isBodyVisible(state);
			boolean translucent = !bodyVisible && !state.isInvisibleToPlayer;
			RenderType renderType = YiShuRenderer.this.getRenderType(state, bodyVisible, translucent, state.appearsGlowing());
			if (renderType == null) {
				return;
			}
			int overlay = LivingEntityRenderer.getOverlayCoords(state, YiShuRenderer.this.getWhiteOverlayProgress(state));
			int baseColor = translucent ? 654311423 : -1;
			int tintedColor = ARGB.multiply(baseColor, YiShuRenderer.this.getModelTint(state));
			YiShuModel.PoseSnapshot snapshot = YiShuModel.PoseSnapshot.from(state);

			submitNodeCollector.submitCustomGeometry(
				poseStack,
				renderType,
				(pose, consumer) -> this.getParentModel().renderCustom(snapshot, pose, consumer, packedLight, overlay, tintedColor)
			);
		}
	}
}
