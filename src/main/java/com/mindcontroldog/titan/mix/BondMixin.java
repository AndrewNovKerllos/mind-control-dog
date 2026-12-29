package com.mindcontroldog.titan.mix;

import com.mindcontroldog.titan.Bond;
import com.mindcontroldog.titan.Minds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class BondMixin implements Bond {
	@Unique
	private Minds.Link stones$link;

	@Inject(method = "asValidTarget", at = @At("HEAD"), cancellable = true)
	private void turned(LivingEntity target, CallbackInfoReturnable<LivingEntity> cir) {
		if (this.stones$link != null && this.stones$link.forced(target)) {
			cir.setReturnValue(target);
		}
	}

	@Override
	public Minds.Link stones$link() {
		return this.stones$link;
	}

	@Override
	public void stones$set(Minds.Link link) {
		this.stones$link = link;
	}

	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void command(CallbackInfo ci) {
		if (this.stones$link != null && Minds.drive((Mob) (Object) this, this.stones$link)) {
			ci.cancel();
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void writeBond(ValueOutput output, CallbackInfo ci) {
		if (this.stones$link != null) {
			this.stones$link.save(output);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void readBond(ValueInput input, CallbackInfo ci) {
		this.stones$link = Minds.Link.read(input);
	}
}
