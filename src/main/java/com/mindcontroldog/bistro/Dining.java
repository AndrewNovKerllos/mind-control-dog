package com.mindcontroldog.bistro;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;

public class Dining {
	static List<Marker> centers(ServerLevel level, AABB box) {
		return level.getEntitiesOfClass(Marker.class, box, m -> m.entityTags().contains("dining67"));
	}

	static void eaten(ServerLevel level, BlockPos pos) {
		for (Marker marker : centers(level, new AABB(pos).inflate(16.0D, 5.0D, 16.0D))) {
			BlockPos d = pos.subtract(marker.blockPosition());
			if (Math.abs(d.getX()) == 10 && Math.abs(d.getZ()) == 10 && d.getY() == 1) {
				marker.addTag("meal" + (d.getX() > 0 ? 1 : 0) + (d.getZ() > 0 ? 1 : 0));
			}
		}
	}

	static boolean full(Marker marker) {
		return marker.entityTags().containsAll(List.of("meal00", "meal10", "meal01", "meal11"));
	}

	public static void tick(ServerLevel level) {
		if (level.getGameTime() % 4L != 0L) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			for (Marker marker : centers(level, player.getBoundingBox().inflate(54.0D, 40.0D, 54.0D))) {
				String tag = "guest_" + player.getUUID();
				boolean inside = Math.abs(player.getX() - marker.getX()) < 23.5D
					&& Math.abs(player.getZ() - marker.getZ()) < 23.5D
					&& player.getY() >= marker.getY() - 1.0D
					&& player.getY() < marker.getY() + 16.0D;
				if (inside == marker.entityTags().contains(tag)) {
					continue;
				}
				List<Actor> staff = level.getEntitiesOfClass(
					Actor.class,
					marker.getBoundingBox().inflate(38.0D, 20.0D, 38.0D),
					a -> a.isAlive() && a.entityTags().contains("staff67")
				);
				if (inside) {
					marker.addTag(tag);
					if (staff.stream().anyMatch(a -> a.getType() == Bistro.DOG && a.isAlive())) {
						player.sendSystemMessage(Component.literal("<贵宾犬> 我等着你回来"));
					}
				} else {
					marker.removeTag(tag);
					if (full(marker) || player.isCreative()) {
						continue;
					}
					boolean chef = false;
					for (Actor actor : staff) {
						if (actor.getType() == Bistro.CHEF || actor.getType() == Bistro.DOG) {
							actor.hunt(player);
							if (actor.getType() == Bistro.CHEF) {
								chef = true;
							}
						}
					}
					if (chef) {
						Actor.guards(level, player, null, player);
					}
				}
			}
		}
	}
}
