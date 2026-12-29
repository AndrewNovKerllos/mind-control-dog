package com.mindcontroldog.titan.mix;

import com.mindcontroldog.bistro.Actor;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Actor.class)
public interface AllyAccess {
	@Accessor("owner")
	UUID stones$owner();

	@Accessor("patron")
	Player stones$patron();
}
