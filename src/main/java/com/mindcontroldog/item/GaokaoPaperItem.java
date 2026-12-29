package com.mindcontroldog.item;

import com.mindcontroldog.block.GaokaoPaperBlock;
import com.mindcontroldog.entity.GuoJianingEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Item for "高考试卷" (Gaokao Exam Paper), with suffix/lore "高考加油".
 * Can be placed flat on a desk or right-clicked in air to inspect the nearest Guo Jianing's study progress.
 */
public class GaokaoPaperItem extends BlockItem {
	public GaokaoPaperItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel) {
			GuoJianingEntity gjn = GaokaoPaperBlock.findNearestGjn(
				serverLevel,
				player.position(),
				GaokaoPaperBlock.SEARCH_RADIUS
			);
			level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.BOOK_PAGE_TURN,
				SoundSource.PLAYERS,
				0.85F,
				1.05F
			);
			GaokaoPaperBlock.sendProgressReport(player, gjn);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
		ItemStack stack,
		TooltipContext context,
		TooltipDisplay tooltipDisplay,
		Consumer<Component> tooltipAdder,
		TooltipFlag flag
	) {
		tooltipAdder.accept(
			Component.translatable("tooltip.mindcontroldog.gaokao_paper.suffix")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
		);
		tooltipAdder.accept(
			Component.translatable("tooltip.mindcontroldog.gaokao_paper.use")
				.withStyle(ChatFormatting.GRAY)
		);
	}
}
