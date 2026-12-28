package com.mindcontroldog.mixin.client;

import com.mindcontroldog.item.RedSausageItem;
import com.mindcontroldog.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Animates the Red Sausage ("红肠") bobbing smoothly up and down in first-person
 * whenever the player holds right-click to shake it.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsAndItemsRendererMixin {
	@Inject(
		method = "submitArmWithItem",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V",
			ordinal = 1
		)
	)
	private void mindcontroldog$applyRedSausageShake(
		PlayerRenderState playerState,
		FirstPersonHandsAndItemsRenderState handState,
		float partialTick,
		float xRot,
		InteractionHand hand,
		float attackAnim,
		ItemStack stack,
		float equipProgress,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		int light,
		CallbackInfo ci
	) {
		if (!stack.is(ModItems.RED_SAUSAGE)) {
			return;
		}
		if (playerState.avatarRenderState == null
			|| !playerState.avatarRenderState.isUsingItem
			|| playerState.avatarRenderState.useItemHand != hand) {
			return;
		}

		float elapsed = (float) (RedSausageItem.USE_DURATION_TICKS - handState.useItemRemainingTicks) + partialTick;
		float wave = Mth.sin(elapsed * 0.95F);
		poseStack.translate(0.0F, wave * 0.18F + 0.06F, -0.05F);
		poseStack.rotateDegrees(Axis.XP, wave * 22.0F);
	}
}
