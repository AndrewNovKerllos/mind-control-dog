package com.mindcontroldog.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Custom skeletal mesh model for 熊喵喵 (Xiong Miao Miao).
 *
 * <p>Uses a dedicated skeletal rig rendered directly through
 * {@link net.minecraft.client.renderer.SubmitNodeCollector#submitCustomGeometry} instead of
 * injecting arbitrary polygons into {@link ModelPart.Cube#polygons}. This avoids cuboid recompilation
 * corruption in Sodium, Iris, ImmediatelyFast, and entity-batching renderers, and isolates pose
 * snapshots across multiple entities during deferred frame rendering.
 */
final class PandaModel extends EntityModel<PandaClient.State> {
	private static final ModelPart EMPTY_ROOT = new ModelPart(List.of(), Map.of());
	private static final float SCALE_EPSILON = 0.001F;
	private static final float INV_16 = 1.0F / 16.0F;
	private static final String[] CAR_WHEELS = {
		"CarWheelFL",
		"CarWheelFR",
		"CarWheelRL",
		"CarWheelRR"
	};
	private static final String[] RIGHT_HAND_CHAIN = {
		"Root",
		"AllBody",
		"Body",
		"UpperBody",
		"RightArmBase",
		"RightArm",
		"RightHand"
	};

	private final Rig rig;

	PandaModel() {
		super(EMPTY_ROOT, RenderTypes::entityCutout);
		this.rig = new Rig();
	}

	@Override
	public void setupAnim(PandaClient.State state) {
		super.setupAnim(state);
		synchronized (this.rig) {
			this.applyPose(PoseSnapshot.from(state));
		}
	}

	void renderCustom(
		PoseSnapshot snapshot,
		PoseStack.Pose basePose,
		VertexConsumer consumer,
		int packedLight,
		int packedOverlay,
		int color
	) {
		if (this.rig.root == null) {
			return;
		}
		PoseStack localStack = new PoseStack();
		localStack.last().set(basePose);
		Quaternionf rotScratch = new Quaternionf();
		Vector3f posScratch = new Vector3f();
		Vector3f normScratch = new Vector3f();

		synchronized (this.rig) {
			this.applyPose(snapshot);
			renderBone(
				this.rig.root,
				localStack,
				consumer,
				packedLight,
				packedOverlay,
				color,
				rotScratch,
				posScratch,
				normScratch
			);
		}
	}

	void renderFlameGreatsword(
		PoseSnapshot snapshot,
		PoseStack.Pose basePose,
		VertexConsumer consumer,
		int packedLight,
		int packedOverlay,
		int color,
		boolean flameAuraPass
	) {
		if (!snapshot.flame || snapshot.deathTime > 0.0F || snapshot.show > 0 || this.rig.root == null) {
			return;
		}
		PoseStack localStack = new PoseStack();
		localStack.last().set(basePose);
		Quaternionf rotScratch = new Quaternionf();
		Vector3f posScratch = new Vector3f();
		Vector3f normScratch = new Vector3f();

		synchronized (this.rig) {
			this.applyPose(snapshot);
			for (String boneName : RIGHT_HAND_CHAIN) {
				Bone bone = this.rig.parts.get(boneName);
				if (bone == null || !bone.visible) {
					return;
				}
				if (bone.x != 0.0F || bone.y != 0.0F || bone.z != 0.0F) {
					localStack.translate(bone.x * INV_16, bone.y * INV_16, bone.z * INV_16);
				}
				if (bone.xRot != 0.0F || bone.yRot != 0.0F || bone.zRot != 0.0F) {
					localStack.rotate(rotScratch.rotationZYX(bone.zRot, bone.yRot, bone.xRot));
				}
				if (bone.xScale != 1.0F || bone.yScale != 1.0F || bone.zScale != 1.0F) {
					localStack.scale(bone.xScale, bone.yScale, bone.zScale);
				}
			}
		}

		// Position & angle the broad Flame Greatsword in the right paw so it rests heroically over the shoulder
		// when idle/walking and sweeps cleanly forward during attacks.
		localStack.translate(0.05F, 0.02F, -0.02F);
		localStack.rotate(rotScratch.rotationZYX(-0.18F, 0.0F, -0.35F));

		PoseStack.Pose pose = localStack.last();
		if (!flameAuraPass) {
			// Pommel (gunmetal)
			emitBox(pose, consumer, -1.2F, 3.8F, -1.2F, 1.2F, 6.0F, 1.2F, 0.0F, 0.5F, 0.5F, 0.75F, packedLight, packedOverlay, color, posScratch, normScratch);
			// Leather-wrapped two-handed grip
			emitBox(pose, consumer, -0.7F, -1.2F, -0.7F, 0.7F, 3.8F, 0.7F, 0.0F, 0.75F, 0.5F, 1.0F, packedLight, packedOverlay, color, posScratch, normScratch);
			// Heavy broad crossguard with glowing core
			emitBox(pose, consumer, -3.9F, -3.2F, -1.25F, 3.9F, -1.2F, 1.25F, 0.0F, 0.5F, 0.5F, 0.75F, packedLight, packedOverlay, color, posScratch, normScratch);
			// Massive broad steel greatsword blade with molten fuller
			emitBox(pose, consumer, -2.2F, -21.5F, -0.52F, 2.2F, -3.2F, 0.52F, 0.0F, 0.0F, 0.5F, 0.5F, packedLight, packedOverlay, color, posScratch, normScratch);
			// Tapered greatsword tip
			emitBox(pose, consumer, -1.45F, -24.0F, -0.42F, 1.45F, -21.5F, 0.42F, 0.08F, 0.0F, 0.42F, 0.14F, packedLight, packedOverlay, color, posScratch, normScratch);
		} else {
			// Animated roaring flame aura fins enveloping the broad blade (rendered full-bright!)
			float pulse = 1.0F + 0.08F * (float) Math.sin(snapshot.ageInTicks * 0.45D);
			float sway = 0.07F * (float) Math.cos(snapshot.ageInTicks * 0.35D);
			float w = 4.3F * pulse;
			float yTop = -25.8F - 0.8F * pulse;
			float yBot = -2.8F;

			// Longitudinal flame fin (XY plane, slightly offset front & back)
			emitDoubleSidedQuad(pose, consumer, -w, yTop, 0.65F + sway, w, yTop, 0.65F + sway, w, yBot, 0.65F, -w, yBot, 0.65F, 0.5F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay, color, posScratch, normScratch);
			emitDoubleSidedQuad(pose, consumer, -w, yTop, -0.65F - sway, w, yTop, -0.65F - sway, w, yBot, -0.65F, -w, yBot, -0.65F, 0.5F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay, color, posScratch, normScratch);
			// Perpendicular cross flame fin (YZ plane so fire looks volumetric from every viewing angle)
			float d = 3.2F * pulse;
			emitDoubleSidedQuad(pose, consumer, sway, yTop, -d, sway, yTop, d, 0.0F, yBot, d, 0.0F, yBot, -d, 0.5F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay, color, posScratch, normScratch);
			// Diagonal crossed flame fins
			float dw = 3.4F * pulse;
			float dd = 2.4F * pulse;
			emitDoubleSidedQuad(pose, consumer, -dw, yTop, -dd, dw, yTop, dd, dw, yBot, dd, -dw, yBot, -dd, 0.5F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay, color, posScratch, normScratch);
			emitDoubleSidedQuad(pose, consumer, -dw, yTop, dd, dw, yTop, -dd, dw, yBot, -dd, -dw, yBot, dd, 0.5F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay, color, posScratch, normScratch);
		}
	}

	private static void emitBox(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		float u0, float v0, float u1, float v1,
		int light, int overlay, int color,
		Vector3f posScratch, Vector3f normScratch
	) {
		// Front (+Z), Back (-Z), Right (+X), Left (-X), Top (-Y), Bottom (+Y)
		emitQuad(pose, consumer, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
		emitQuad(pose, consumer, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
		emitQuad(pose, consumer, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
		emitQuad(pose, consumer, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
		emitQuad(pose, consumer, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
		emitQuad(pose, consumer, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
	}

	private static void emitDoubleSidedQuad(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		float x2, float y2, float z2,
		float x3, float y3, float z3,
		float u0, float v0, float u1, float v1,
		int light, int overlay, int color,
		Vector3f posScratch, Vector3f normScratch
	) {
		emitQuad(pose, consumer, 0, 1, 0, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, u0, v0, u1, v1, light, overlay, color, posScratch, normScratch);
		emitQuad(pose, consumer, 0, 1, 0, x1, y1, z1, x0, y0, z0, x3, y3, z3, x2, y2, z2, u1, v0, u0, v1, light, overlay, color, posScratch, normScratch);
	}

	private static void emitQuad(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		float nxIn, float nyIn, float nzIn,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		float x2, float y2, float z2,
		float x3, float y3, float z3,
		float u0, float v0, float u1, float v1,
		int light, int overlay, int color,
		Vector3f posScratch, Vector3f normScratch
	) {
		Matrix4f matrix = pose.pose();
		pose.transformNormal(nxIn, nyIn, nzIn, normScratch);
		float nx = normScratch.x, ny = normScratch.y, nz = normScratch.z;
		matrix.transformPosition(x0 * INV_16, y0 * INV_16, z0 * INV_16, posScratch);
		consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, u0, v0, overlay, light, nx, ny, nz);
		matrix.transformPosition(x1 * INV_16, y1 * INV_16, z1 * INV_16, posScratch);
		consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, u1, v0, overlay, light, nx, ny, nz);
		matrix.transformPosition(x2 * INV_16, y2 * INV_16, z2 * INV_16, posScratch);
		consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, u1, v1, overlay, light, nx, ny, nz);
		matrix.transformPosition(x3 * INV_16, y3 * INV_16, z3 * INV_16, posScratch);
		consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, u0, v1, overlay, light, nx, ny, nz);
	}

	@Nullable
	private Bone part(String name) {
		return this.rig.parts.get(name);
	}

	private void setVisible(String name, boolean visible) {
		Bone bone = this.part(name);
		if (bone != null) {
			bone.visible = visible;
		}
	}

	private void playClip(String name, float time, boolean loop) {
		Clip clip = this.rig.clips.get(name);
		if (clip != null) {
			clip.play(time, loop);
		}
	}

	private void applyPose(PoseSnapshot state) {
		for (Bone bone : this.rig.allBones) {
			bone.resetPose();
		}
		for (Bone bone : this.rig.steel) {
			bone.visible = state.metal;
		}
		for (Bone bone : this.rig.expressions) {
			bone.visible = false;
		}

		this.setVisible("BladeLeftHand", state.armed && !state.flame);
		this.setVisible("BladeRightHand", state.armed && !state.flame);
		this.setVisible("CoolCar", false);
		this.setVisible("CoolSunglasses", false);
		this.setVisible("DigHoeRoot", false);
		this.setVisible("DigDirtRoot", false);
		this.setVisible("SlashSwordRoot", false);

		float timeSec = state.ageInTicks * 0.05F;

		if (state.deathTime > 0.0F) {
			this.playClip("death", state.deathTime * 0.05F, false);
		} else if (state.show > 0 && !state.armed && !state.sitting) {
			this.playClip("extra" + state.show, state.showSeconds, false);
			if (state.show == 1) {
				Bone activeExpr = null;
				for (Bone expr : this.rig.expressions) {
					if (expr.visible && (activeExpr == null || expr.xScale > activeExpr.xScale)) {
						activeExpr = expr;
					}
					expr.visible = false;
				}
				if (activeExpr == null) {
					activeExpr = this.part("FaceDefault");
				}
				if (activeExpr != null) {
					activeExpr.visible = true;
					activeExpr.xScale = 1.0F;
					activeExpr.yScale = 1.0F;
					activeExpr.zScale = 1.0F;
				}
			}
			if (state.show == 2) {
				float steer = 0.23F * (float) Math.sin(state.showSeconds * 3.62D);
				Bone wheel = this.part("CarSteeringWheel");
				if (wheel != null) {
					wheel.zRot += steer * 2.0F;
				}
				Bone flSteer = this.part("CarWheelFLSteer");
				if (flSteer != null) {
					flSteer.yRot += steer;
				}
				Bone frSteer = this.part("CarWheelFRSteer");
				if (frSteer != null) {
					frSteer.yRot += steer;
				}
				float spin = state.showSeconds * 5.0F;
				for (String wheelName : CAR_WHEELS) {
					Bone w = this.part(wheelName);
					if (w != null) {
						w.xRot -= spin;
					}
				}
			}
		} else {
			boolean running = state.walkAnimationSpeed > 0.65F;
			String clipName;
			if (state.sitting) {
				clipName = "sit";
			} else if (state.isInWater) {
				clipName = "swim";
			} else if (state.air) {
				clipName = "jump";
			} else if (state.walkAnimationSpeed > 0.05F) {
				clipName = running ? "run" : "walk";
			} else {
				clipName = "idle";
			}

			if (state.hurt > 1.0F && !state.sitting) {
				this.playClip("attacked", Math.max(0.0F, (10.0F - state.hurt) * 0.05F), false);
			} else {
				this.playClip(clipName, timeSec, true);
			}

			Bone head = this.part("AllHead");
			if (head != null) {
				head.yRot += Math.clamp(state.yRot, -48.0F, 48.0F) * 0.013F;
				head.xRot += Math.clamp(state.xRot, -30.0F, 34.0F) * 0.012F;
			}

			Bone tail = this.part("TailWag");
			if (tail != null) {
				tail.yRot += (float) Math.sin(timeSec * 5.0F) * 0.32F;
			}

			float twitch = (float) (Math.pow(Math.max(0.0D, Math.cos(timeSec * 2.3D)), 22.0D)
				* Math.sin(timeSec * 35.0F)
				* 0.18D);
			Bone rightEar = this.part("RightEarTwitch");
			if (rightEar != null) {
				rightEar.zRot += twitch;
			}
			Bone leftEar = this.part("LeftEarTwitch");
			if (leftEar != null) {
				leftEar.zRot -= twitch;
			}

			if (state.flame) {
				float attackSin = (float) Math.sin(state.attack * Math.PI);
				float stride = (float) Math.sin(state.walkAnimationPos) * state.walkAnimationSpeed * 0.12F;
				Bone rightArm = this.part("RightArm");
				if (rightArm != null) {
					rightArm.setRotation(
						-1.15F + stride + 1.85F * attackSin,
						-0.18F - 0.35F * attackSin,
						0.25F + 0.32F * attackSin
					);
				}
				Bone leftArm = this.part("LeftArm");
				if (leftArm != null) {
					leftArm.setRotation(
						-0.68F - stride * 0.6F - 0.25F * attackSin,
						0.48F,
						-0.38F
					);
				}
				Bone upperBody = this.part("UpperBody");
				if (upperBody != null) {
					upperBody.yRot += 0.35F * attackSin;
				}
				Bone flameHead = this.part("AllHead");
				if (flameHead != null) {
					flameHead.xRot += 0.08F;
				}
			} else if (state.armed) {
				float attackSin = (float) Math.sin(state.attack * Math.PI);
				float stride = (float) Math.sin(state.walkAnimationPos) * state.walkAnimationSpeed * 0.15F;
				Bone rightArm = this.part("RightArm");
				if (rightArm != null) {
					rightArm.setRotation(
						-0.995F + stride - 1.04F * attackSin,
						-0.38F * attackSin,
						-0.14F + 0.52F * attackSin
					);
				}
				Bone leftArm = this.part("LeftArm");
				if (leftArm != null) {
					leftArm.setRotation(
						-0.995F - stride - 0.85F * attackSin,
						0.38F * attackSin,
						0.14F - 0.52F * attackSin
					);
				}
				Bone upperBody = this.part("UpperBody");
				if (upperBody != null) {
					upperBody.yRot += 0.23F * attackSin;
				}
			}
		}

		Bone root = this.rig.root;
		if (root != null) {
			root.x *= 1.4F;
			root.y = 24.0F + root.y * 1.4F;
			root.z *= 1.4F;
			root.xScale *= 1.4F;
			root.yScale *= 1.4F;
			root.zScale *= 1.4F;
		}
	}

	private static void renderBone(
		Bone bone,
		PoseStack poseStack,
		VertexConsumer consumer,
		int packedLight,
		int packedOverlay,
		int color,
		Quaternionf rotScratch,
		Vector3f posScratch,
		Vector3f normScratch
	) {
		if (!bone.visible) {
			return;
		}
		if (Math.min(Math.abs(bone.xScale), Math.min(Math.abs(bone.yScale), Math.abs(bone.zScale))) <= SCALE_EPSILON) {
			return;
		}
		if (bone.polys.length == 0 && bone.children.isEmpty()) {
			return;
		}

		poseStack.pushPose();
		if (bone.x != 0.0F || bone.y != 0.0F || bone.z != 0.0F) {
			poseStack.translate(bone.x * INV_16, bone.y * INV_16, bone.z * INV_16);
		}
		if (bone.xRot != 0.0F || bone.yRot != 0.0F || bone.zRot != 0.0F) {
			poseStack.rotate(rotScratch.rotationZYX(bone.zRot, bone.yRot, bone.xRot));
		}
		if (bone.xScale != 1.0F || bone.yScale != 1.0F || bone.zScale != 1.0F) {
			poseStack.scale(bone.xScale, bone.yScale, bone.zScale);
		}

		if (bone.polys.length > 0) {
			PoseStack.Pose pose = poseStack.last();
			Matrix4f matrix = pose.pose();
			for (Poly poly : bone.polys) {
				pose.transformNormal(poly.nx, poly.ny, poly.nz, normScratch);
				float nx = normScratch.x;
				float ny = normScratch.y;
				float nz = normScratch.z;

				matrix.transformPosition(poly.x0, poly.y0, poly.z0, posScratch);
				consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, poly.u0, poly.v0, packedOverlay, packedLight, nx, ny, nz);

				matrix.transformPosition(poly.x1, poly.y1, poly.z1, posScratch);
				consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, poly.u1, poly.v1, packedOverlay, packedLight, nx, ny, nz);

				matrix.transformPosition(poly.x2, poly.y2, poly.z2, posScratch);
				consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, poly.u2, poly.v2, packedOverlay, packedLight, nx, ny, nz);

				matrix.transformPosition(poly.x3, poly.y3, poly.z3, posScratch);
				consumer.addVertex(posScratch.x, posScratch.y, posScratch.z, color, poly.u3, poly.v3, packedOverlay, packedLight, nx, ny, nz);
			}
		}

		for (Bone child : bone.children) {
			renderBone(child, poseStack, consumer, packedLight, packedOverlay, color, rotScratch, posScratch, normScratch);
		}
		poseStack.popPose();
	}

	record PoseSnapshot(
		float ageInTicks,
		float deathTime,
		float walkAnimationPos,
		float walkAnimationSpeed,
		float yRot,
		float xRot,
		boolean isInWater,
		boolean metal,
		boolean flame,
		boolean armed,
		boolean sitting,
		boolean air,
		int show,
		float showSeconds,
		float attack,
		float hurt
	) {
		static PoseSnapshot from(PandaClient.State state) {
			return new PoseSnapshot(
				state.ageInTicks,
				state.deathTime,
				state.walkAnimationPos,
				state.walkAnimationSpeed,
				state.yRot,
				state.xRot,
				state.isInWater,
				state.metal,
				state.flame,
				state.armed,
				state.sitting,
				state.air,
				state.show,
				state.showSeconds,
				state.attack,
				state.hurt
			);
		}
	}

	private static final class Poly {
		final float nx, ny, nz;
		final float x0, y0, z0, u0, v0;
		final float x1, y1, z1, u1, v1;
		final float x2, y2, z2, u2, v2;
		final float x3, y3, z3, u3, v3;

		Poly(
			float nx, float ny, float nz,
			float x0, float y0, float z0, float u0, float v0,
			float x1, float y1, float z1, float u1, float v1,
			float x2, float y2, float z2, float u2, float v2,
			float x3, float y3, float z3, float u3, float v3
		) {
			this.nx = nx;
			this.ny = ny;
			this.nz = nz;
			this.x0 = x0 * INV_16;
			this.y0 = y0 * INV_16;
			this.z0 = z0 * INV_16;
			this.u0 = u0;
			this.v0 = v0;
			this.x1 = x1 * INV_16;
			this.y1 = y1 * INV_16;
			this.z1 = z1 * INV_16;
			this.u1 = u1;
			this.v1 = v1;
			this.x2 = x2 * INV_16;
			this.y2 = y2 * INV_16;
			this.z2 = z2 * INV_16;
			this.u2 = u2;
			this.v2 = v2;
			this.x3 = x3 * INV_16;
			this.y3 = y3 * INV_16;
			this.z3 = z3 * INV_16;
			this.u3 = u3;
			this.v3 = v3;
		}
	}

	private static final class Bone {
		final float initX, initY, initZ;
		final float initXRot, initYRot, initZRot;
		final Poly[] polys;
		final List<Bone> children = new ArrayList<>();

		float x, y, z;
		float xRot, yRot, zRot;
		float xScale = 1.0F;
		float yScale = 1.0F;
		float zScale = 1.0F;
		boolean visible = true;

		Bone(float x, float y, float z, float xRot, float yRot, float zRot, Poly[] polys) {
			this.initX = x;
			this.initY = y;
			this.initZ = z;
			this.initXRot = xRot;
			this.initYRot = yRot;
			this.initZRot = zRot;
			this.polys = polys;
			this.resetPose();
		}

		void resetPose() {
			this.x = this.initX;
			this.y = this.initY;
			this.z = this.initZ;
			this.xRot = this.initXRot;
			this.yRot = this.initYRot;
			this.zRot = this.initZRot;
			this.xScale = 1.0F;
			this.yScale = 1.0F;
			this.zScale = 1.0F;
			this.visible = true;
		}

		void setRotation(float xRot, float yRot, float zRot) {
			this.xRot = xRot;
			this.yRot = yRot;
			this.zRot = zRot;
		}
	}

	private static final class Rig {
		final Map<String, Bone> parts = new LinkedHashMap<>();
		final List<Bone> allBones = new ArrayList<>();
		final Map<String, Clip> clips = new HashMap<>();
		final List<Bone> steel = new ArrayList<>();
		final List<Bone> expressions = new ArrayList<>();
		@Nullable
		final Bone root;

		Rig() {
			try (DataInputStream in = new DataInputStream(
				new BufferedInputStream(
					Objects.requireNonNull(
						PandaModel.class.getResourceAsStream("/assets/mindcontroldog/panda.bin"),
						"Missing /assets/mindcontroldog/panda.bin"
					)
				)
			)) {
				int boneCount = in.readInt();
				for (int i = 0; i < boneCount; i++) {
					String name = in.readUTF();
					String parentName = in.readUTF();
					float px = in.readFloat();
					float py = in.readFloat();
					float pz = in.readFloat();
					float rx = in.readFloat();
					float ry = in.readFloat();
					float rz = in.readFloat();
					int polyCount = in.readInt();
					Poly[] polys = new Poly[polyCount];
					for (int p = 0; p < polyCount; p++) {
						float nx = in.readFloat();
						float ny = in.readFloat();
						float nz = in.readFloat();
						float x0 = in.readFloat(), y0 = in.readFloat(), z0 = in.readFloat(), u0 = in.readFloat(), v0 = in.readFloat();
						float x1 = in.readFloat(), y1 = in.readFloat(), z1 = in.readFloat(), u1 = in.readFloat(), v1 = in.readFloat();
						float x2 = in.readFloat(), y2 = in.readFloat(), z2 = in.readFloat(), u2 = in.readFloat(), v2 = in.readFloat();
						float x3 = in.readFloat(), y3 = in.readFloat(), z3 = in.readFloat(), u3 = in.readFloat(), v3 = in.readFloat();
						polys[p] = new Poly(
							nx, ny, nz,
							x0, y0, z0, u0, v0,
							x1, y1, z1, u1, v1,
							x2, y2, z2, u2, v2,
							x3, y3, z3, u3, v3
						);
					}
					Bone bone = new Bone(px, py, pz, rx, ry, rz, polys);
					this.parts.put(name, bone);
					this.allBones.add(bone);
					if (!parentName.isEmpty()) {
						Bone parent = this.parts.get(parentName);
						if (parent != null) {
							parent.children.add(bone);
						}
					}
					if (name.startsWith("Steel")) {
						this.steel.add(bone);
					}
					if (name.startsWith("Lele")) {
						this.expressions.add(bone);
					}
				}

				this.root = this.parts.get("Root");

				int clipCount = in.readInt();
				for (int i = 0; i < clipCount; i++) {
					String clipName = in.readUTF();
					float duration = in.readFloat();
					int frames = in.readInt();
					int trackCount = in.readInt();
					Track[] tracks = new Track[trackCount];
					for (int t = 0; t < trackCount; t++) {
						String boneName = in.readUTF();
						Bone target = Objects.requireNonNull(this.parts.get(boneName), "Missing bone: " + boneName);
						float[] keys = new float[frames * 9];
						for (int k = 0; k < keys.length; k++) {
							keys[k] = in.readFloat();
						}
						tracks[t] = new Track(target, keys);
					}
					this.clips.put(clipName, new Clip(duration, frames, tracks));
				}

				if (in.read() != -1) {
					throw new IOException("Unexpected trailing animation data");
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}

	private record Clip(float duration, int frames, Track[] tracks) {
		void play(float time, boolean loop) {
			if (this.frames <= 0 || this.tracks.length == 0) {
				return;
			}
			if (this.frames == 1 || this.duration <= 0.0F) {
				for (Track track : this.tracks) {
					track.animate(0, 0, 0.0F);
				}
				return;
			}

			float localTime;
			if (loop) {
				localTime = time % this.duration;
				if (localTime < 0.0F) {
					localTime += this.duration;
				}
			} else {
				localTime = time;
			}

			float framePos = Math.clamp(localTime / this.duration, 0.0F, 1.0F) * (this.frames - 1);
			int idx = Math.min((int) framePos, this.frames - 2);
			float alpha = framePos - idx;
			int a = idx * 9;
			int b = a + 9;
			for (Track track : this.tracks) {
				track.animate(a, b, alpha);
			}
		}
	}

	private record Track(Bone bone, float[] keys) {
		private float sample(int a, int b, float alpha) {
			float start = this.keys[a];
			return start + alpha * (this.keys[b] - start);
		}

		void animate(int a, int b, float alpha) {
			this.bone.x += this.sample(a, b, alpha);
			this.bone.y += this.sample(a + 1, b + 1, alpha);
			this.bone.z += this.sample(a + 2, b + 2, alpha);
			this.bone.xRot += this.sample(a + 3, b + 3, alpha);
			this.bone.yRot += this.sample(a + 4, b + 4, alpha);
			this.bone.zRot += this.sample(a + 5, b + 5, alpha);
			this.bone.xScale = this.sample(a + 6, b + 6, alpha);
			this.bone.yScale = this.sample(a + 7, b + 7, alpha);
			this.bone.zScale = this.sample(a + 8, b + 8, alpha);
			this.bone.visible = Math.min(this.bone.xScale, Math.min(this.bone.yScale, this.bone.zScale)) > SCALE_EPSILON;
		}
	}
}
