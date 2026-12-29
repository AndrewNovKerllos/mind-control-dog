package com.mindcontroldog.titan;

import com.mindcontroldog.MindControlDogMod;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumSet;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

final class Apparitions {
    static void register() {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, TitanPack.GHOST, GhostRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, TitanPack.HAMMER, HammerRenderer::new);
    }

    static final class SpiritState extends LivingEntityRenderState {
        boolean rush;
    }

    static final class Slam extends EntityRenderState {
        float time;
    }

    static final class GhostRenderer extends MobRenderer<GunMu, SpiritState, SpiritModel> {
        GhostRenderer(EntityRendererProvider.Context context) {
            super(context, new SpiritModel(), 0.22F);
        }

        @Override
        public SpiritState createRenderState() {
            return new SpiritState();
        }

        @Override
        public Identifier getTextureLocation(SpiritState state) {
            return MindControlDogMod.id("textures/entity/gun_mu.png");
        }

        @Override
        public void extractRenderState(GunMu entity, SpiritState state, float partialTicks) {
            super.extractRenderState(entity, state, partialTicks);
            state.rush = entity.isAggressive();
        }
    }

    static final class HammerRenderer extends EntityRenderer<GoldenHammer, Slam> {
        final HammerModel model = new HammerModel();

        HammerRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public Slam createRenderState() {
            return new Slam();
        }

        @Override
        public void extractRenderState(GoldenHammer entity, Slam state, float partialTicks) {
            super.extractRenderState(entity, state, partialTicks);
            state.time = entity.age(partialTicks);
        }

        @Override
        public void submit(Slam state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
            poseStack.pushPose();
            poseStack.scale(1.0F, -1.0F, -1.0F);
            collector.submitModel(
                    this.model,
                    state,
                    poseStack,
                    MindControlDogMod.id("textures/entity/mie_jian_guo.png"),
                    15728880,
                    OverlayTexture.NO_OVERLAY,
                    0
            );
            poseStack.popPose();
            super.submit(state, poseStack, collector, camera);
        }
    }

    static final class SpiritModel extends EntityModel<SpiritState> {
        SpiritModel() {
            super(mesh());
        }

        static ModelPart mesh() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition cloak = root.addOrReplaceChild(
                    "cloak",
                    CubeListBuilder.create()
                            .texOffs(63, 16).addBox(-4.4F, -6.0F, -2.5F, 8.8F, 11.0F, 5.0F)
                            .texOffs(10, 196).addBox(-4.8F, -5.7F, -2.9F, 9.6F, 11.2F, 1.0F)
                            .texOffs(133, 182).addBox(-4.0F, -6.25F, -3.1F, 8.0F, 0.76F, 5.0F)
                            .texOffs(14, 193).addBox(-3.0F, 4.0F, -2.45F, 6.0F, 4.0F, 5.0F)
                            .texOffs(51, 167).addBox(-1.0F, 4.8F, -2.65F, 2.0F, 1.8F, 0.7F),
                    PartPose.offset(0.0F, 12.0F, 0.0F)
            );
            cloak.addOrReplaceChild(
                    "portrait",
                    CubeListBuilder.create()
                            .texOffs(0, 0)
                            .addBox(-94.0F, -117.0F, 0.0F, 188.0F, 234.0F, 0.0F, EnumSet.of(Direction.NORTH)),
                    PartPose.offset(0.0F, -0.05F, -3.04F)
            );
            for (int side : new int[]{-1, 1}) {
                CubeListBuilder wing = CubeListBuilder.create();
                for (int i = 0; i < 6; i++) {
                    float len = 10.0F - i * 1.35F;
                    float y = -5.6F + i * 1.76F;
                    wing.texOffs(6, 194).addBox(side > 0 ? 0.0F : -len, y, -0.5F, len, 1.9F, 1.25F);
                    wing.texOffs(19, 44).addBox(side > 0 ? 0.1F : 1.0F - len, y, -0.74F, len - 1.1F, 1.15F, 1.6F);
                }
                cloak.addOrReplaceChild("wing" + side, wing, PartPose.offset(side * 3.4F, 1.8F, 1.7F));
                cloak.addOrReplaceChild(
                        "arm" + side,
                        CubeListBuilder.create()
                                .texOffs(153, 193).addBox(-1.25F, 0.0F, -1.2F, 2.5F, 5.0F, 2.4F)
                                .texOffs(62, 15).addBox(-1.2F, 4.0F, -1.3F, 2.4F, 2.5F, 2.5F)
                                .texOffs(32, 25).addBox(-1.0F, 5.0F, -1.45F, 2.0F, 1.3F, 0.5F),
                        PartPose.offset(side * 4.5F, 2.0F, 0.0F)
                );
            }
            for (int i = 0; i < 3; i++) {
                cloak.addOrReplaceChild(
                        "tail" + i,
                        CubeListBuilder.create()
                                .texOffs(3, 193).addBox(-1.12F, 0.0F, -1.2F, 2.24F, 3.0F, 2.4F)
                                .texOffs(144, 213).addBox(-0.68F, 2.0F, -0.6F, 1.36F, i == 1 ? 3.0F : 2.0F, 1.6F),
                        PartPose.offset(1.8F * (i - 1), 7.0F, 0.0F)
                );
            }
            return LayerDefinition.create(mesh, 188, 234).bakeRoot();
        }

        @Override
        public void setupAnim(SpiritState state) {
            super.setupAnim(state);
            ModelPart cloak = this.root.getChild("cloak");
            float age = state.ageInTicks;
            cloak.y += 0.36F * (float) Math.sin(0.27D * age);
            cloak.yRot = state.yRot * 0.012F;
            cloak.xRot = state.xRot * 0.008F + (state.rush ? 0.2F : 0.0F);
            ModelPart portrait = cloak.getChild("portrait");
            portrait.xScale = portrait.yScale = portrait.zScale = 0.045F;
            for (int side : new int[]{-1, 1}) {
                ModelPart wing = cloak.getChild("wing" + side);
                wing.zRot = -side * 0.32F;
                wing.yRot = -side * (0.58F + 0.55F * (float) Math.sin(age * 0.91D));
                ModelPart arm = cloak.getChild("arm" + side);
                arm.zRot = -side * 0.41F;
                arm.xRot = state.rush ? -1.78F : -0.4F + 0.24F * (float) Math.sin(age * 0.18D);
            }
            for (int i = 0; i < 3; i++) {
                ModelPart tail = cloak.getChild("tail" + i);
                tail.xRot = (state.rush ? 1.2F : 0.53F) + 0.29F * (float) Math.sin(0.28D * age + i);
                tail.zRot = 0.22F * (float) Math.sin(age * 0.36D + i);
            }
        }
    }

    static final class HammerModel extends EntityModel<Slam> {
        HammerModel() {
            super(mesh());
        }

        static CubeListBuilder bar(CubeListBuilder builder, int tile, float cx, float cy, float cz, float w, float h, float d) {
            return builder.texOffs((tile % 8) * 512, (tile / 8) * 384)
                    .addBox(cx - w / 2.0F, cy - h / 2.0F, cz - d / 2.0F, w, h, d, CubeDeformation.NONE, 8.0F, 8.0F);
        }

        static ModelPart mesh() {
            MeshDefinition mesh = new MeshDefinition();
            CubeListBuilder head = CubeListBuilder.create();
            for (int i = 0; i < 3; i++) {
                float w = 86 - i * 10;
                float d = 46 + i * 12;
                bar(head, 16, 0.0F, -5.0F, 0.0F, w, 10.0F, d);
                bar(head, 20, 0.0F, -8.0F, 0.0F, w + 1.0F, 4.0F, d + 1.0F);
                bar(head, 18, 0.0F, -2.0F, 0.0F, w + 1.0F, 2.0F, d + 1.0F);
            }
            for (int side : new int[]{-1, 1}) {
                for (int i = -2; i <= 2; i++) {
                    bar(head, 16, i * 13, -8.0F, side * 35.5F, 9.0F, 9.0F, 2.0F);
                    bar(head, 24 + i + 2, i * 13, -8.0F, side * 37, 6.0F, 6.0F, 2.0F);
                    bar(head, 21, i * 13 - 1, -9.0F, side * 38, 2.0F, 2.0F, 1.0F);
                }
            }
            for (int i = 0; i <= 125; i++) {
                float t = i / 125.0F;
                float a = t * 19.4F;
                float r = 27.0F * (1.0F - t);
                float s = 29.0F - 19.0F * t;
                float x = (float) Math.cos(a) * r - 8.0F * t;
                float z = (float) Math.sin(a) * r;
                float y = -17.0F - 54.0F * t;
                if (t > 0.82F) {
                    x += 23.0F * (t - 0.82F) / 0.18F;
                    y -= 10.0F * (t - 0.82F) / 0.18F;
                }
                bar(head, 18, x, y + 2.0F, z, s, s * 0.9F, s);
                bar(head, 19, x, y, z, s + 0.2F, s * 0.8F, s + 0.2F);
                bar(head, 20, x, y - s * 0.29F, z, s * 0.92F, s * 0.39F, s * 0.92F);
                if (i % 4 == 0) {
                    bar(head, 21, x, y - s * 0.45F, z, s * 0.65F, 2.0F, s * 0.65F);
                }
            }
            bar(head, 20, 17.0F, -82.0F, 0.0F, 8.0F, 10.0F, 8.0F);
            bar(head, 21, 21.0F, -87.0F, 0.0F, 6.0F, 6.0F, 6.0F);

            PartDefinition headPart = mesh.getRoot().addOrReplaceChild("head", head, PartPose.ZERO);
            CubeListBuilder grip = CubeListBuilder.create();
            bar(grip, 16, 50.0F, 0.0F, 0.0F, 112.0F, 12.0F, 12.0F);
            bar(grip, 19, 39.0F, 0.0F, 0.0F, 50.0F, 14.0F, 14.0F);
            for (int i = 0; i < 7; i++) {
                bar(grip, 17, 60 + i * 6, 0.0F, 0.0F, 2.0F, 14.0F, 14.0F);
            }
            bar(grip, 20, 102.0F, 0.0F, 0.0F, 10.0F, 20.0F, 20.0F);
            bar(grip, 18, 110.0F, 0.0F, 0.0F, 7.0F, 15.0F, 15.0F);
            bar(grip, 26, 115.0F, 0.0F, 0.0F, 5.0F, 10.0F, 10.0F);
            headPart.addOrReplaceChild("grip", grip, PartPose.offsetAndRotation(15.0F, -28.0F, 0.0F, 0.0F, 0.0F, -0.35F));

            return LayerDefinition.create(mesh, 512, 512).bakeRoot();
        }

        @Override
        public void setupAnim(Slam state) {
            super.setupAnim(state);
            ModelPart head = this.root.getChild("head");
            float time = state.time;
            float fall = Math.clamp((time - 11.0F) / 11.0F, 0.0F, 1.0F);
            float height = 1.0F - fall * fall;
            float scale = Math.clamp(time / 6.0F, 0.01F, 1.0F) * Math.clamp((29.0F - time) / 5.0F, 0.01F, 1.0F);
            head.xScale = head.yScale = head.zScale = scale;
            head.y = -132.0F * height - 7.0F * (float) Math.sin(Math.PI * fall);
            head.yRot = 0.28F + height * 1.35F;
            head.zRot = -height * 0.72F;
        }
    }
}
