package com.mindcontroldog.client;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.PandaPack;
import com.mindcontroldog.entity.XiongMiaoMiao;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class PandaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PandaPack.CAT, Renderer::new);
	}

	public static final class Renderer extends MobRenderer<XiongMiaoMiao, State, PandaModel> {
		private static final Identifier SKIN = MindControlDogMod.id("textures/entity/xiong_miao_miao.png");
		private static final Identifier FLAME_SWORD_TEX = MindControlDogMod.id("textures/entity/flame_greatsword_3d.png");

		public Renderer(EntityRendererProvider.Context context) {
			super(context, new PandaModel(), 0.44F);
			this.addLayer(new PandaMeshLayer(this));
			this.addLayer(new FlameGreatswordLayer(this));
		}

		@Override
		public State createRenderState() {
			return new State();
		}

		@Override
		public Identifier getTextureLocation(State state) {
			return SKIN;
		}

		@Override
		protected float getFlipDegrees() {
			// Prevent vanilla 90-degree sideways death flip from compounding with the custom death clip.
			return 0.0F;
		}

		@Override
		protected AABB getBoundingBoxForCulling(XiongMiaoMiao entity, float partialTick) {
			AABB box = super.getBoundingBoxForCulling(entity, partialTick);
			if (entity.show() == 2) {
				// Expand frustum bounds while driving the sports car (extra2) so the car never pops out.
				return box.inflate(1.8D, 0.5D, 1.8D);
			}
			if (entity.flame()) {
				return box.inflate(1.4D, 1.0D, 1.4D);
			}
			return box.inflate(0.5D, 0.3D, 0.5D);
		}

		@Override
		@Nullable
		protected RenderType getRenderType(State state, boolean bodyVisible, boolean translucent, boolean glowing) {
			if (translucent) {
				return RenderTypes.entityTranslucent(this.getTextureLocation(state));
			}
			return super.getRenderType(state, bodyVisible, translucent, glowing);
		}

		@Override
		public void extractRenderState(XiongMiaoMiao entity, State state, float partialTick) {
			super.extractRenderState(entity, state, partialTick);
			state.metal = entity.metal();
			state.flame = entity.flame();
			state.armed = entity.armed();
			state.sitting = entity.isInSittingPose();
			state.air = !entity.onGround();
			state.show = entity.show();
			state.showSeconds = Math.max(0.0F, (entity.showTime() + partialTick) * 0.05F);
			state.attack = entity.getSwingAnimation(partialTick);
			state.hurt = entity.hurtTime - partialTick;
		}

		private final class PandaMeshLayer extends RenderLayer<State, PandaModel> {
			PandaMeshLayer(Renderer renderer) {
				super(renderer);
			}

			@Override
			public void submit(
				PoseStack poseStack,
				SubmitNodeCollector submitNodeCollector,
				int packedLight,
				State state,
				float yRot,
				float xRot
			) {
				boolean bodyVisible = Renderer.this.isBodyVisible(state);
				boolean translucent = !bodyVisible && !state.isInvisibleToPlayer;
				RenderType renderType = Renderer.this.getRenderType(state, bodyVisible, translucent, state.appearsGlowing());
				if (renderType == null) {
					return;
				}
				int overlay = LivingEntityRenderer.getOverlayCoords(state, Renderer.this.getWhiteOverlayProgress(state));
				int baseColor = translucent ? 654311423 : -1;
				int tintedColor = ARGB.multiply(baseColor, Renderer.this.getModelTint(state));
				PandaModel.PoseSnapshot snapshot = PandaModel.PoseSnapshot.from(state);

				submitNodeCollector.submitCustomGeometry(
					poseStack,
					renderType,
					(pose, consumer) -> this.getParentModel().renderCustom(snapshot, pose, consumer, packedLight, overlay, tintedColor)
				);
			}
		}

		private final class FlameGreatswordLayer extends RenderLayer<State, PandaModel> {
			FlameGreatswordLayer(Renderer renderer) {
				super(renderer);
			}

			@Override
			public void submit(
				PoseStack poseStack,
				SubmitNodeCollector submitNodeCollector,
				int packedLight,
				State state,
				float yRot,
				float xRot
			) {
				if (!state.flame || state.deathTime > 0.0F || state.show > 0) {
					return;
				}
				boolean bodyVisible = Renderer.this.isBodyVisible(state);
				if (!bodyVisible && state.isInvisibleToPlayer) {
					return;
				}
				int overlay = LivingEntityRenderer.getOverlayCoords(state, Renderer.this.getWhiteOverlayProgress(state));
				int bladeColor = bodyVisible ? -1 : 654311423;
				PandaModel.PoseSnapshot snapshot = PandaModel.PoseSnapshot.from(state);

				// Pass 1: Heavy metallic broad greatsword blade, guard, grip & pommel
				submitNodeCollector.submitCustomGeometry(
					poseStack,
					RenderTypes.entityCutout(FLAME_SWORD_TEX),
					(pose, consumer) -> this.getParentModel().renderFlameGreatsword(
						snapshot, pose, consumer, packedLight, overlay, bladeColor, false
					)
				);
				// Pass 2: Full-bright glowing animated 3D flame sheath wrapping the blade
				submitNodeCollector.submitCustomGeometry(
					poseStack,
					RenderTypes.entityTranslucent(FLAME_SWORD_TEX),
					(pose, consumer) -> this.getParentModel().renderFlameGreatsword(
						snapshot, pose, consumer, LightCoordsUtil.FULL_BRIGHT, overlay, bladeColor, true
					)
				);
			}
		}
	}

	static final class State extends LivingEntityRenderState {
		boolean metal;
		boolean flame;
		boolean armed;
		boolean sitting;
		boolean air;
		int show;
		float showSeconds;
		float attack;
		float hurt;
	}
}
