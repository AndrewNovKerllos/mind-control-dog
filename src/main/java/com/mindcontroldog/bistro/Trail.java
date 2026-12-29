package com.mindcontroldog.bistro;

import com.mindcontroldog.MindControlDogMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class Trail extends SavedData {
	record Step(BlockPos pos, BlockState original, long end) {
		static Codec<Step> codec = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Step::pos),
			BlockState.CODEC.fieldOf("state").forGetter(Step::original),
			Codec.LONG.fieldOf("until").forGetter(Step::end)
		).apply(instance, Step::new));
	}

	static final SavedDataType<Trail> TYPE = new SavedDataType<>(
		MindControlDogMod.id("sauce_trail"),
		Trail::new,
		RecordCodecBuilder.create(instance -> instance.group(
			Step.codec.listOf().fieldOf("steps").forGetter(t -> List.copyOf(t.steps.values())),
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).fieldOf("users").forGetter(t -> t.users)
		).apply(instance, Trail::new)),
		null
	);

	final Map<BlockPos, Step> steps = new HashMap<>();
	final Map<UUID, Long> users = new HashMap<>();

	Trail() {
	}

	Trail(List<Step> steps, Map<UUID, Long> users) {
		for (Step step : steps) {
			this.steps.put(step.pos, step);
		}
		this.users.putAll(users);
	}

	public static Trail get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	void start(ServerLevel level, Player player) {
		this.users.put(player.getUUID(), level.getGameTime() + 200L);
		this.setDirty();
	}

	public void tick(ServerLevel level) {
		long now = level.getGameTime();
		if (this.users.values().removeIf(end -> end < now)) {
			this.setDirty();
		}
		for (UUID id : this.users.keySet()) {
			if (level.getEntity(id) instanceof Player player && player.onGround()) {
				BlockPos pos = player.getOnPos().immutable();
				BlockState state = level.getBlockState(pos);
				if (state.hasBlockEntity()
					|| !state.getFluidState().isEmpty()
					|| state.getDestroySpeed(level, pos) < 0.0F
					|| state.is(Blocks.DYED_TERRACOTTA.brown())
					|| !state.isCollisionShapeFullBlock(level, pos)
					|| !player.mayBuild()
					|| level.getServer().isUnderSpawnProtection(level, pos, player)) {
					continue;
				}
				if (level.setBlock(pos, Blocks.DYED_TERRACOTTA.brown().defaultBlockState(), 2)) {
					this.steps.put(pos, new Step(pos, state, now + 400L));
					this.setDirty();
				}
			}
		}
		Iterator<Step> it = this.steps.values().iterator();
		while (it.hasNext()) {
			Step step = it.next();
			if (now < step.end || !level.hasChunkAt(step.pos)) {
				continue;
			}
			if (level.getBlockState(step.pos).is(Blocks.DYED_TERRACOTTA.brown())) {
				level.setBlock(step.pos, step.original, 2);
			}
			it.remove();
			this.setDirty();
		}
	}
}
