package com.mindcontroldog.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

class GjnCabinBuilderTest {
	@Test
	void allRotationsStayStrictlyInsideSevenByFiveBySevenFootprint() {
		BlockPos origin = new BlockPos(100, 64, -200);
		for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
			Rotation rot = GjnCabinBuilder.rotationForEntrance(dir);
			for (int lx = 0; lx < GjnCabinBuilder.WIDTH; lx++) {
				for (int ly = 0; ly < GjnCabinBuilder.HEIGHT; ly++) {
					for (int lz = 0; lz < GjnCabinBuilder.DEPTH; lz++) {
						BlockPos p = GjnCabinBuilder.toWorldPos(origin, rot, lx, ly, lz);
						assertTrue(p.getX() >= origin.getX() && p.getX() < origin.getX() + GjnCabinBuilder.WIDTH);
						assertTrue(p.getY() >= origin.getY() && p.getY() < origin.getY() + GjnCabinBuilder.HEIGHT);
						assertTrue(p.getZ() >= origin.getZ() && p.getZ() < origin.getZ() + GjnCabinBuilder.DEPTH);
					}
				}
			}
		}
	}

	@Test
	void entranceDoorRotatesToRequestedCardinalEdge() {
		BlockPos origin = new BlockPos(0, 64, 0);
		// Door is at local (3, 1, 6):
		assertEquals(new BlockPos(3, 65, 6), GjnCabinBuilder.toWorldPos(origin, GjnCabinBuilder.rotationForEntrance(Direction.SOUTH), 3, 1, 6));
		assertEquals(new BlockPos(0, 65, 3), GjnCabinBuilder.toWorldPos(origin, GjnCabinBuilder.rotationForEntrance(Direction.WEST), 3, 1, 6));
		assertEquals(new BlockPos(3, 65, 0), GjnCabinBuilder.toWorldPos(origin, GjnCabinBuilder.rotationForEntrance(Direction.NORTH), 3, 1, 6));
		assertEquals(new BlockPos(6, 65, 3), GjnCabinBuilder.toWorldPos(origin, GjnCabinBuilder.rotationForEntrance(Direction.EAST), 3, 1, 6));
	}
}
