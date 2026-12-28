package com.mindcontroldog.client.model;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.client.render.MindControlDogRenderState;
import com.mindcontroldog.entity.MindControlDogEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * High-detail 3D model for the Mind Control Dog ("脑控狗"), closely modeled after the reference image:
 * - Lean, athletic short-haired hound proportions (deep chest, tucked waist, slender legs, white paws, curved tail).
 * - Refined hound skull with tapered muzzle, articulated panting/snapping lower jaw, and semi-floppy folded-back ears.
 * - Cybernetic black LED-studded collar with hanging throat transmitter tag.
 * - Metallic cheek/chin neural harness and temple emitter pods.
 * - Multi-layered floating translucent glowing cyan holographic mind-control visor-crown and side emitter wings.
 *
 * Uses a 0.5-scale root anchored at exact ground level (y = 24.0) with a 128x128 UV atlas for 2x voxel fidelity.
 */
public class MindControlDogModel extends EntityModel<MindControlDogRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION =
		new ModelLayerLocation(MindControlDogMod.id("mind_control_dog"), "main");

	private final ModelPart dogRoot;
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart rightEar;
	private final ModelPart leftEar;
	private final ModelPart hologramCrown;
	private final ModelPart holoWingRight;
	private final ModelPart holoWingLeft;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart tailBase;
	private final ModelPart tailMid;
	private final ModelPart tailTip;

	public MindControlDogModel(ModelPart root) {
		super(root);
		this.dogRoot = root.getChild("dog");
		this.body = this.dogRoot.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.body.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.rightEar = this.head.getChild("right_ear");
		this.leftEar = this.head.getChild("left_ear");
		this.hologramCrown = this.head.getChild("hologram_crown");
		this.holoWingRight = this.head.getChild("holo_wing_right");
		this.holoWingLeft = this.head.getChild("holo_wing_left");
		this.rightFrontLeg = this.dogRoot.getChild("right_front_leg");
		this.leftFrontLeg = this.dogRoot.getChild("left_front_leg");
		this.rightHindLeg = this.dogRoot.getChild("right_hind_leg");
		this.leftHindLeg = this.dogRoot.getChild("left_hind_leg");
		this.tailBase = this.body.getChild("tail_base");
		this.tailMid = this.tailBase.getChild("tail_mid");
		this.tailTip = this.tailMid.getChild("tail_tip");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		// Anchor at y = 24.0 (ground) and scale 0.5x so 1 model unit = 1/32 block, y = 0 is ground.
		PartDefinition dog = root.addOrReplaceChild(
			"dog",
			CubeListBuilder.create(),
			PartPose.offset(0.0F, 24.0F, 0.0F).withScale(0.5F)
		);

		// Sculpted athletic hound torso: deep chest, tucked waist, muscular hindquarters.
		PartDefinition body = dog.addOrReplaceChild(
			"body",
			CubeListBuilder.create()
				// Deep chest (Z: -11..0, Y: -6..4 relative to body => world Y: -24..-14)
				.texOffs(0, 0)
				.addBox(-5.0F, -6.0F, -11.0F, 10.0F, 10.0F, 11.0F)
				// Tapered waist / tucked hound abdomen (Z: 0..7)
				.texOffs(44, 0)
				.addBox(-4.0F, -5.5F, 0.0F, 8.0F, 8.0F, 7.0F)
				// Muscular hindquarters / rump (Z: 7..13)
				.texOffs(76, 0)
				.addBox(-4.5F, -5.5F, 7.0F, 9.0F, 8.0F, 6.0F),
			PartPose.offset(0.0F, -18.0F, 0.0F)
		);

		// Angled hound neck + thick black cybernetic LED collar + throat transmitter tag.
		body.addOrReplaceChild(
			"neck",
			CubeListBuilder.create()
				.texOffs(0, 23)
				.addBox(-3.5F, -8.5F, -3.5F, 7.0F, 10.0F, 7.0F)
				// Cybernetic collar wrapping around the neck
				.texOffs(30, 23)
				.addBox(-4.0F, -5.8F, -4.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.25F))
				// Hanging front metallic transmitter tag on the throat
				.texOffs(64, 23)
				.addBox(-1.5F, -3.6F, -4.8F, 3.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -3.2F, -9.4F, 0.36F, 0.0F, 0.0F)
		);

		// Refined hound head + metallic cheek/chin neural harness + temple holographic emitter pods.
		PartDefinition head = body.addOrReplaceChild(
			"head",
			CubeListBuilder.create()
				// Hound skull
				.texOffs(0, 41)
				.addBox(-4.5F, -4.5F, -5.0F, 9.0F, 8.0F, 8.0F)
				// Tapered athletic snout / muzzle
				.texOffs(36, 41)
				.addBox(-2.5F, -1.5F, -11.0F, 5.0F, 4.0F, 6.0F)
				// Wet black nose tip
				.texOffs(60, 41)
				.addBox(-1.5F, -1.8F, -12.0F, 3.0F, 2.0F, 1.0F)
				// Cybernetic neural headset band across crown
				.texOffs(86, 62)
				.addBox(-5.0F, -5.2F, -3.5F, 10.0F, 1.0F, 4.0F)
				// Sleek neural cheek straps wrapping behind eyes down to chin
				.texOffs(86, 69)
				.addBox(-5.0F, -4.2F, -3.0F, 1.0F, 7.0F, 2.0F)
				.texOffs(96, 69)
				.addBox(4.0F, -4.2F, -3.0F, 1.0F, 7.0F, 2.0F)
				// Under-jaw metallic neural chin strap hugging the lower skull
				.texOffs(86, 81)
				.addBox(-4.5F, 2.8F, -3.0F, 9.0F, 1.0F, 2.0F)
				// Temple holographic projector pods
				.texOffs(86, 86)
				.addBox(-5.8F, -4.8F, -3.5F, 2.0F, 3.0F, 4.0F)
				.texOffs(100, 86)
				.addBox(3.8F, -4.8F, -3.5F, 2.0F, 3.0F, 4.0F),
			PartPose.offset(0.0F, -9.8F, -12.4F)
		);

		// Articulated lower jaw for panting while sprinting and snapping while attacking.
		head.addOrReplaceChild(
			"jaw",
			CubeListBuilder.create()
				.texOffs(36, 53)
				.addBox(-2.0F, 0.0F, -5.5F, 4.0F, 2.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 2.0F, -5.0F, 0.12F, 0.0F, 0.0F)
		);

		// Semi-floppy folded-back hound ears draped sleekly along the sides of the head.
		head.addOrReplaceChild(
			"right_ear",
			CubeListBuilder.create()
				.texOffs(70, 41)
				.addBox(-1.5F, 0.0F, -2.0F, 2.0F, 6.0F, 4.0F),
			PartPose.offsetAndRotation(-4.2F, -3.5F, -0.5F, -0.22F, -0.15F, 0.36F)
		);
		head.addOrReplaceChild(
			"left_ear",
			CubeListBuilder.create()
				.texOffs(84, 41)
				.addBox(-0.5F, 0.0F, -2.0F, 2.0F, 6.0F, 4.0F),
			PartPose.offsetAndRotation(4.2F, -3.5F, -0.5F, -0.22F, 0.15F, -0.36F)
		);

		// Floating translucent glowing cyan holographic mind-control HUD visor-crown (rendered via emissive layer).
		head.addOrReplaceChild(
			"hologram_crown",
			CubeListBuilder.create()
				// Outer wide translucent glowing cyan rectangular projection screen
				.texOffs(0, 98)
				.addBox(-7.5F, -0.5F, -5.5F, 15.0F, 1.0F, 10.0F)
				// Second elevated inner glowing wireframe HUD frame for 3D holographic depth
				.texOffs(50, 98)
				.addBox(-5.0F, -1.6F, -4.0F, 10.0F, 1.0F, 7.0F)
				// Glowing brow projection rim along front edge
				.texOffs(0, 112)
				.addBox(-6.5F, 0.3F, -6.0F, 13.0F, 1.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -6.8F, -2.2F, 0.14F, 0.0F, 0.0F)
		);

		// Angled glowing cyan holographic ear-wing projections flanking the temples.
		head.addOrReplaceChild(
			"holo_wing_right",
			CubeListBuilder.create()
				.texOffs(86, 98)
				.addBox(-4.0F, -0.5F, -2.5F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(-5.3F, -4.8F, -1.5F, 0.14F, 0.10F, -0.42F)
		);
		head.addOrReplaceChild(
			"holo_wing_left",
			CubeListBuilder.create()
				.texOffs(106, 98)
				.addBox(0.0F, -0.5F, -2.5F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(5.3F, -4.8F, -1.5F, 0.14F, -0.10F, 0.42F)
		);

		// Slender athletic front legs with crisp forward-extending white paws touching y = 0.
		dog.addOrReplaceChild(
			"right_front_leg",
			CubeListBuilder.create()
				.texOffs(0, 62)
				.addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
				.texOffs(0, 76)
				.addBox(-1.5F, 9.0F, -1.5F, 3.0F, 5.0F, 3.0F)
				.texOffs(0, 86)
				.addBox(-1.5F, 14.0F, -2.5F, 3.0F, 2.0F, 4.0F),
			PartPose.offset(-3.5F, -16.0F, -8.5F)
		);
		dog.addOrReplaceChild(
			"left_front_leg",
			CubeListBuilder.create()
				.texOffs(16, 62)
				.addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
				.texOffs(16, 76)
				.addBox(-1.5F, 9.0F, -1.5F, 3.0F, 5.0F, 3.0F)
				.texOffs(16, 86)
				.addBox(-1.5F, 14.0F, -2.5F, 3.0F, 2.0F, 4.0F),
			PartPose.offset(3.5F, -16.0F, -8.5F)
		);

		// Muscular hind legs with offset shin/hock profile and crisp white paws touching y = 0.
		dog.addOrReplaceChild(
			"right_hind_leg",
			CubeListBuilder.create()
				.texOffs(32, 62)
				.addBox(-1.5F, -1.0F, -2.0F, 3.0F, 9.0F, 4.0F)
				.texOffs(32, 77)
				.addBox(-1.5F, 8.0F, -1.0F, 3.0F, 6.0F, 3.0F)
				.texOffs(32, 88)
				.addBox(-1.5F, 14.0F, -2.5F, 3.0F, 2.0F, 4.0F),
			PartPose.offset(-3.5F, -16.0F, 9.5F)
		);
		dog.addOrReplaceChild(
			"left_hind_leg",
			CubeListBuilder.create()
				.texOffs(48, 62)
				.addBox(-1.5F, -1.0F, -2.0F, 3.0F, 9.0F, 4.0F)
				.texOffs(48, 77)
				.addBox(-1.5F, 8.0F, -1.0F, 3.0F, 6.0F, 3.0F)
				.texOffs(48, 88)
				.addBox(-1.5F, 14.0F, -2.5F, 3.0F, 2.0F, 4.0F),
			PartPose.offset(3.5F, -16.0F, 9.5F)
		);

		// Gracefully upward-curved 3-segment hound tail.
		PartDefinition tailBase = body.addOrReplaceChild(
			"tail_base",
			CubeListBuilder.create()
				.texOffs(66, 62)
				.addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -3.8F, 11.8F, 0.42F, 0.0F, 0.0F)
		);
		PartDefinition tailMid = tailBase.addOrReplaceChild(
			"tail_mid",
			CubeListBuilder.create()
				.texOffs(66, 73)
				.addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.36F, 0.0F, 0.0F)
		);
		tailMid.addOrReplaceChild(
			"tail_tip",
			CubeListBuilder.create()
				.texOffs(66, 82)
				.addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 4.5F, 0.32F, 0.0F, 0.0F)
		);

		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(MindControlDogRenderState state) {
		super.setupAnim(state);

		float age = state.ageInTicks;
		float walkPos = state.walkAnimationPos;
		float walkSpeed = Math.min(state.walkAnimationSpeed, 1.0F);
		boolean attacking = state.controlState == MindControlDogEntity.STATE_ATTACKING;
		boolean following = state.controlState == MindControlDogEntity.STATE_FOLLOWING;

		// Head look tracking
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;

		// Subtle breathing & predator crouch when attacking
		float breathe = Mth.sin(age * 0.12F) * 0.25F;
		this.body.y += breathe;
		if (attacking) {
			// Lean forward aggressively during target pursuit
			this.body.xRot += 0.06F + Mth.sin(walkPos * 0.85F) * 0.08F * walkSpeed;
			this.neck.xRot += 0.14F;
			this.head.xRot -= 0.08F;
		} else {
			this.body.xRot += Mth.sin(walkPos * 0.7F) * 0.03F * walkSpeed;
		}

		// Athletic gait: bounding gallop when attacking/sprinting, crisp trot when walking
		if (attacking && walkSpeed > 0.25F) {
			float gallopPhase = walkPos * 0.9F;
			float stride = 1.15F * walkSpeed;
			this.rightFrontLeg.xRot = Mth.cos(gallopPhase) * stride;
			this.leftFrontLeg.xRot = Mth.cos(gallopPhase + 0.45F) * stride;
			this.rightHindLeg.xRot = Mth.cos(gallopPhase + Mth.PI) * stride;
			this.leftHindLeg.xRot = Mth.cos(gallopPhase + Mth.PI + 0.45F) * stride;
			this.body.y -= Math.abs(Mth.sin(gallopPhase)) * 1.4F * walkSpeed;
		} else {
			float trotPhase = walkPos * 0.75F;
			float stride = 1.05F * walkSpeed;
			this.rightFrontLeg.xRot = Mth.cos(trotPhase) * stride;
			this.leftFrontLeg.xRot = Mth.cos(trotPhase + Mth.PI) * stride;
			this.rightHindLeg.xRot = Mth.cos(trotPhase + Mth.PI) * stride;
			this.leftHindLeg.xRot = Mth.cos(trotPhase) * stride;
		}

		// Lower jaw animation: subtle panting while moving, sharp snap on bite
		float pant = Mth.sin(age * (attacking ? 0.55F : 0.35F)) * 0.05F;
		float jawOpen = 0.08F + walkSpeed * 0.14F + pant + state.biteProgress * 0.42F;
		if (attacking) {
			jawOpen += 0.12F;
		}
		this.jaw.xRot = Math.clamp(jawOpen, 0.03F, 0.65F);

		// Expressive ear bounce while running
		float earBounce = Mth.sin(walkPos * 0.85F) * 0.10F * walkSpeed;
		this.rightEar.zRot += earBounce;
		this.leftEar.zRot -= earBounce;

		// Multi-segment curved tail wag
		float wagSpeed = attacking ? 0.65F : (following ? 0.45F : 0.20F);
		float wagAmp = attacking ? 0.22F : (following ? 0.32F : 0.14F);
		float wag = Mth.sin(age * wagSpeed) * wagAmp;
		this.tailBase.yRot = wag * 0.65F;
		this.tailMid.yRot = Mth.sin(age * wagSpeed - 0.5F) * wagAmp * 0.85F;
		this.tailTip.yRot = Mth.sin(age * wagSpeed - 1.0F) * wagAmp;
		if (attacking) {
			// Tail held sleekly straighter/higher during sprint
			this.tailBase.xRot -= 0.12F;
		}

		// Subtle holographic levitation & wing hum
		float holoBob = Mth.sin(age * (attacking ? 0.32F : 0.16F)) * 0.25F;
		this.hologramCrown.y += holoBob;
		float wingHum = Mth.sin(age * (attacking ? 0.42F : 0.20F)) * 0.05F;
		this.holoWingRight.zRot -= wingHum;
		this.holoWingLeft.zRot += wingHum;
	}
}
