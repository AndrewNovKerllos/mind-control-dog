package com.mindcontroldog.arsenal;

import com.mindcontroldog.MindControlDogMod;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class DogClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Arsenal.DOG, Renderer::new);
	}

	static final class State extends LivingEntityRenderState {
		boolean sit;
		boolean tame;
		float guard;
		float swing;
	}

	static final class Renderer extends MobRenderer<BladeDog, State, Model> {
		Renderer(EntityRendererProvider.Context context) {
			super(context, new Model(), 0.54F);
		}

		@Override
		public State createRenderState() {
			return new State();
		}

		@Override
		public Identifier getTextureLocation(State state) {
			return MindControlDogMod.id("textures/entity/blade_dog.png");
		}

		@Override
		public void extractRenderState(BladeDog entity, State state, float partialTick) {
			super.extractRenderState(entity, state, partialTick);
			state.sit = entity.isInSittingPose();
			state.tame = entity.isTame();
			state.guard = entity.guarding() ? Math.min(1.0F, (entity.getTicksUsingItem() + partialTick) / 5.0F) : 0.0F;
			state.swing = entity.getSwingAnimation(partialTick);
		}
	}

	static final class Model extends EntityModel<State> {
		Model() {
			super(mesh());
		}

		static CubeListBuilder box(
			CubeListBuilder builder,
			int tile,
			float x,
			float y,
			float z,
			float sx,
			float sy,
			float sz
		) {
			return builder.texOffs((tile % 5) * 50, (tile / 5) * 32).addBox(x, y, z, sx, sy, sz);
		}

		static CubeListBuilder cube(int tile, float x, float y, float z, float sx, float sy, float sz) {
			return box(CubeListBuilder.create(), tile, x, y, z, sx, sy, sz);
		}

		static ModelPart mesh() {
			MeshDefinition meshDefinition = new MeshDefinition();
			PartDefinition root = meshDefinition.getRoot();

			CubeListBuilder bodyCubes = cube(0, -6.0F, -5.0F, -5.0F, 12.0F, 10.0F, 10.0F);
			box(bodyCubes, 1, -7.0F, -3.5F, -4.0F, 14.0F, 7.0F, 8.0F);
			box(bodyCubes, 2, -5.0F, -4.0F, -5.25F, 10.0F, 8.0F, 1.0F);
			box(bodyCubes, 3, -4.0F, -3.0F, -5.4F, 8.0F, 6.0F, 1.0F);
			box(bodyCubes, 2, -3.0F, 3.9F, -5.0F, 6.0F, 1.3F, 1.0F);
			box(bodyCubes, 1, -5.0F, 4.0F, -4.0F, 10.0F, 2.0F, 8.0F);
			PartDefinition body = root.addOrReplaceChild("body", bodyCubes, PartPose.offset(0.0F, 15.7F, 0.0F));

			body.addOrReplaceChild(
				"collar",
				box(
					cube(9, -5.6F, -3.8F, -5.65F, 11.2F, 1.2F, 10.0F),
					14,
					-1.0F,
					-4.0F,
					-5.95F,
					2.0F,
					2.0F,
					1.0F
				),
				PartPose.ZERO
			);

			CubeListBuilder headCubes = cube(0, -6.0F, -4.5F, -5.0F, 12.0F, 9.0F, 10.0F);
			box(headCubes, 0, -5.0F, -5.25F, -4.0F, 10.0F, 1.5F, 8.0F);
			box(headCubes, 2, -6.5F, 0.5F, -5.15F, 13.0F, 3.5F, 8.0F);
			box(headCubes, 3, -4.0F, 0.0F, -6.3F, 8.0F, 3.5F, 3.0F);
			box(headCubes, 2, -3.0F, -0.5F, -7.0F, 6.0F, 3.6F, 2.0F);
			box(headCubes, 4, -1.5F, -0.9F, -7.65F, 3.0F, 1.55F, 1.0F);
			box(headCubes, 5, -1.05F, -0.74F, -7.7F, 1.0F, 0.4F, 0.2F);
			box(headCubes, 6, -0.22F, 0.5F, -7.1F, 0.44F, 1.35F, 0.3F);
			box(headCubes, 6, -2.55F, 1.68F, -7.12F, 5.1F, 0.43F, 0.3F);
			for (int side : new int[] { -1, 1 }) {
				float ex = side * 3.38F;
				box(headCubes, 0, side * 5.9F - 0.42F, -2.95F, -4.6F, 0.84F, 4.0F, 8.0F);
				box(headCubes, 1, ex - 1.27F, -2.21F, -5.09F, 2.54F, 2.35F, 0.4F);
				box(headCubes, 4, ex - 1.0F, -2.0F, -5.3F, 2.0F, 1.86F, 0.5F);
				box(headCubes, 7, ex - 0.58F, -1.87F, -5.4F, 0.63F, 0.63F, 0.3F);
				box(headCubes, 2, ex - 0.94F, -3.37F, -5.12F, 1.88F, 0.73F, 0.3F);
				box(headCubes, 6, side * 2.57F - 0.22F, 1.27F, -7.1F, 0.44F, 0.65F, 0.25F);
				box(headCubes, 2, side * 5 - 0.78F, -0.44F, -5.2F, 1.56F, 1.4F, 1.0F);
			}
			PartDefinition head = body.addOrReplaceChild("head", headCubes, PartPose.offset(0.0F, -7.0F, -1.4F));

			for (int side : new int[] { -1, 1 }) {
				CubeListBuilder earCubes = cube(0, -1.85F, -2.4F, -1.5F, 3.7F, 3.0F, 3.0F);
				box(earCubes, 0, -1.2F, -3.35F, -1.2F, 2.4F, 2.0F, 2.4F);
				box(earCubes, 1, -0.65F, -4.0F, -1.0F, 1.3F, 1.0F, 2.0F);
				box(earCubes, 6, -1.15F, -2.0F, -1.6F, 2.3F, 2.4F, 0.4F);
				box(earCubes, 6, -0.67F, -2.8F, -1.35F, 1.34F, 1.2F, 0.4F);
				box(earCubes, 8, -0.68F, -1.25F, -1.7F, 1.36F, 1.5F, 0.4F);
				head.addOrReplaceChild(
					"ear" + side,
					earCubes,
					PartPose.offsetAndRotation(side * 4.4F, -4.0F, -1.0F, 0.0F, 0.0F, side * 0.24F)
				);

				CubeListBuilder legCubes = cube(1, -2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F);
				box(legCubes, 0, -2.1F, 2.0F, -3.5F, 4.2F, 2.0F, 5.0F);
				for (int toe = -1; toe <= 1; toe++) {
					box(legCubes, 2, toe * 1.31F - 0.56F, 2.6F, -3.8F, 1.12F, 1.4F, 1.0F);
				}
				root.addOrReplaceChild("leg" + side, legCubes, PartPose.offset(side * 4.55F, 20.0F, 0.0F));

				CubeListBuilder armCubes = cube(0, -1.9F, -1.6F, -4.75F, 3.8F, 3.8F, 6.4F);
				box(armCubes, 2, -1.85F, -1.6F, -6.4F, 3.7F, 3.65F, 2.5F);
				for (int finger = 0; finger < 3; finger++) {
					box(armCubes, 3, -1.64F, -1.5F + 1.15F * finger, -6.7F, 3.3F, 0.91F, 1.0F);
				}
				body.addOrReplaceChild("arm" + side, armCubes, PartPose.offset(side * 7, 0.0F, -1.0F));
			}

			CubeListBuilder knifeCubes = cube(4, -0.79F, -3.4F, -0.68F, 1.58F, 7.0F, 1.36F);
			box(knifeCubes, 5, -1.0F, 3.0F, -0.8F, 2.0F, 1.0F, 1.6F);
			box(knifeCubes, 5, -1.66F, -3.85F, -0.75F, 3.32F, 0.8F, 1.5F);
			box(knifeCubes, 11, -1.5F, -13.0F, -0.45F, 3.0F, 9.25F, 0.9F);
			box(knifeCubes, 12, -1.57F, -13.0F, -0.5F, 0.8F, 9.25F, 1.0F);
			box(knifeCubes, 13, 0.75F, -13.0F, -0.5F, 0.75F, 9.25F, 1.0F);
			box(knifeCubes, 11, -1.18F, -14.35F, -0.45F, 2.25F, 1.5F, 0.9F);
			box(knifeCubes, 12, -0.85F, -15.45F, -0.45F, 1.15F, 1.3F, 0.9F);
			body.getChild("arm-1").addOrReplaceChild(
				"knife",
				knifeCubes,
				PartPose.offsetAndRotation(0.0F, 0.0F, -5.1F, 0.0F, -0.25F, -0.14F)
			);

			CubeListBuilder shieldCubes = cube(5, -0.8F, -3.0F, -0.4F, 1.6F, 6.0F, 2.0F);
			int[] widths = new int[] { 3, 5, 6, 6, 6, 6, 5, 4, 3, 2, 1 };
			for (int row = 0; row < widths.length; row++) {
				int w = widths[row];
				float y = row * 1.5F - 8.0F;
				box(shieldCubes, 11, -w, y, -1.0F, w * 2, 1.5F, 1.5F);
				if (row > 0 && w > 1) {
					box(shieldCubes, 9, 1 - w, y, -1.08F, 2 * w - 2, 1.5F, 0.2F);
					for (int side : new int[] { -1, 1 }) {
						box(shieldCubes, 10, side * 1.98F - 0.18F, y, -1.13F, 0.36F, 1.5F, 0.2F);
						if (row % 2 == 0) {
							box(shieldCubes, 13, side * (w - 0.54F) - 0.27F, y + 0.48F, -1.29F, 0.54F, 0.54F, 0.5F);
						}
					}
				}
			}
			box(shieldCubes, 11, -0.54F, -7.65F, -1.32F, 1.08F, 15.0F, 0.6F);
			box(shieldCubes, 11, -5.65F, -1.73F, -1.36F, 11.3F, 1.13F, 0.6F);
			box(shieldCubes, 5, -2.2F, -3.4F, -1.6F, 4.4F, 4.4F, 1.0F);
			box(shieldCubes, 11, -1.8F, -3.0F, -2.1F, 3.6F, 3.6F, 1.0F);
			box(shieldCubes, 12, -1.1F, -2.3F, -2.6F, 2.2F, 2.2F, 1.0F);
			body.getChild("arm1").addOrReplaceChild("shield", shieldCubes, PartPose.offset(0.0F, 0.0F, -7.65F));

			CubeListBuilder tailCubes = cube(0, -1.7F, -6.0F, -1.0F, 3.4F, 7.0F, 3.0F);
			box(tailCubes, 0, -1.7F, -7.0F, 0.0F, 3.4F, 3.0F, 4.0F);
			box(tailCubes, 2, -1.75F, -6.0F, 2.5F, 3.5F, 4.0F, 2.5F);
			body.addOrReplaceChild("tail", tailCubes, PartPose.offset(0.0F, 1.0F, 4.6F));

			return LayerDefinition.create(meshDefinition, 256, 256).bakeRoot();
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			ModelPart body = this.root.getChild("body");
			ModelPart head = body.getChild("head");
			ModelPart armLeft = body.getChild("arm-1");
			ModelPart armRight = body.getChild("arm1");
			ModelPart shield = armRight.getChild("shield");

			float age = state.ageInTicks;
			float guard = state.guard;
			float walk = state.sit ? 0.0F : state.walkAnimationSpeed * (1.0F - guard);
			float stride = (float) Math.sin(state.walkAnimationPos * 0.98D) * walk;
			float idle = (float) Math.sin(age * 0.125D);
			float slash = (float) Math.sin(state.swing * Math.PI) * (1.0F - guard);

			body.getChild("collar").visible = state.tame;
			body.y += idle * 0.13F - Math.abs(stride) * 0.85F + guard * 0.76F;
			body.zRot = stride * 0.09F;
			body.yRot = -slash * 0.42F + guard * 0.18F;

			head.yRot = state.yRot * 0.013F - body.yRot;
			head.xRot = state.xRot * 0.012F + slash * 0.2F + guard * 0.14F;
			head.zRot = idle * 0.033F + (state.sit ? 0.12F : 0.0F);

			body.getChild("tail").zRot = (float) Math.sin(age * (state.tame ? 0.42D : 0.22D))
				* (state.tame ? 0.8F : 0.42F);

			for (int side : new int[] { -1, 1 }) {
				ModelPart leg = this.root.getChild("leg" + side);
				leg.xRot = side * stride * 1.1F;
				head.getChild("ear" + side).zRot += side * (0.09F * idle + 0.24F * guard);
				if (state.sit) {
					leg.xRot = -1.32F;
					leg.y = 21.4F;
					leg.z = -2.0F;
				}
			}

			armLeft.yRot = 0.52F - 0.49F * slash;
			armLeft.xRot = idle * 0.04F + stride * 0.22F - 0.15F * guard;
			armLeft.xRot += -0.57F * slash;
			armLeft.zRot = -slash * 0.34F;
			armLeft.getChild("knife").xRot = slash * (1.87F - 0.58F * (float) Math.sin(state.swing * 6.283D));

			armRight.yRot = -0.55F + guard * 1.1F;
			armRight.xRot = -stride * 0.18F - guard * 0.36F;
			armRight.z -= guard * 3.7F;
			shield.yRot = -armRight.yRot - 0.38F * (1.0F - guard);
			shield.xRot = -armRight.xRot;
			shield.zRot = stride * 0.09F;

			if (state.sit) {
				body.y += 1.65F;
				armRight.y -= 1.75F;
				armLeft.xRot += 0.18F;
				head.xRot -= 0.12F;
			}
		}
	}
}
