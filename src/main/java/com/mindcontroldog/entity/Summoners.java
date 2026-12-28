package com.mindcontroldog.entity;

import com.mindcontroldog.MindControlDogMod;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

final class Summoners extends SavedData {
	private static final SavedDataType<Summoners> TYPE = new SavedDataType<>(
		MindControlDogMod.id("active_summoners"),
		Summoners::new,
		UUIDUtil.CODEC.listOf().xmap(
			list -> {
				Summoners data = new Summoners();
				data.active.addAll(list);
				return data;
			},
			data -> List.copyOf(data.active)
		),
		null
	);

	final Set<UUID> active = new HashSet<>();

	static Summoners get(ServerLevel level) {
		return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	void mark(UUID id, boolean present) {
		boolean changed = present ? this.active.add(id) : this.active.remove(id);
		if (changed) {
			this.setDirty();
		}
	}
}
