package com.mindcontroldog.block;

import com.mindcontroldog.entity.GuoJianingEntity;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Desk block: "高考试卷" (Gaokao Exam Paper).
 * Right-clicking checks the linked (or nearest within 48 blocks) Guo Jianing's study progress,
 * study efficiency, elapsed exam days, and current status.
 */
public class GaokaoPaperBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public static final double SEARCH_RADIUS = 48.0D;

	private static final VoxelShape SHAPE = Block.box(1.5D, 0.0D, 1.5D, 14.5D, 0.8D, 14.5D);

	public GaokaoPaperBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	@Nullable
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GaokaoPaperBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		BlockHitResult hitResult
	) {
		if (level instanceof ServerLevel serverLevel) {
			GuoJianingEntity gjn = findLinkedOrNearestGjn(serverLevel, pos);
			level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.85F, 1.05F);
			sendProgressReport(player, gjn);
		}
		return InteractionResult.SUCCESS;
	}

	@Nullable
	public static GuoJianingEntity findLinkedOrNearestGjn(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof GaokaoPaperBlockEntity paperBe) {
			UUID ownerUuid = paperBe.getOwnerGjnUuid();
			if (ownerUuid != null) {
				Entity entity = level.getEntity(ownerUuid);
				if (entity instanceof GuoJianingEntity gjn && gjn.isAlive()) {
					return gjn;
				}
			}
		}
		return findNearestGjn(level, Vec3.atCenterOf(pos), SEARCH_RADIUS);
	}

	@Nullable
	public static GuoJianingEntity findNearestGjn(ServerLevel level, Vec3 center, double radius) {
		AABB box = new AABB(center, center).inflate(radius);
		List<GuoJianingEntity> list = level.getEntitiesOfClass(
			GuoJianingEntity.class,
			box,
			GuoJianingEntity::isAlive
		);
		return list.stream()
			.min(Comparator.comparingDouble(g -> g.position().distanceToSqr(center)))
			.orElse(null);
	}

	public static void sendProgressReport(Player player, @Nullable GuoJianingEntity gjn) {
		if (gjn == null) {
			player.sendSystemMessage(
				Component.translatable("message.mindcontroldog.gaokao_paper.no_gjn")
					.withStyle(ChatFormatting.GRAY)
			);
			return;
		}
		String progressStr = String.format("%.2f", gjn.getStudyProgress());
		String efficiencyStr = String.format("%.2f", gjn.getStudyEfficiency());
		int days = gjn.getElapsedDaysDisplay();
		Component statusComp = gjn.getStatusDisplayComponent();

		player.sendSystemMessage(
			Component.translatable(
				"message.mindcontroldog.gaokao_paper.report",
				progressStr,
				"3.10",
				efficiencyStr,
				days,
				statusComp
			)
		);
	}
}
