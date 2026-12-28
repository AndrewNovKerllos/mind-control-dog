package com.mindcontroldog.item;

import com.mindcontroldog.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Scallion Wrap ("大葱卷饼"):
 * - Dropped by Shandong Person upon death.
 * - Eating restores ALL hunger (20/20 food level + full 20.0 saturation) and plays the
 *   custom "78891剥皮老妈妈鸡嘎子" sound effect.
 */
public class ScallionWrapItem extends Item {
	public static final FoodProperties FOOD_PROPERTIES = new FoodProperties.Builder()
		.nutrition(20)
		.saturationModifier(0.5F)
		.alwaysEdible()
		.build();

	public ScallionWrapItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
		ItemStack result = super.finishUsingItem(stack, level, livingEntity);
		if (level instanceof ServerLevel serverLevel) {
			if (livingEntity instanceof Player player) {
				player.getFoodData().setFoodLevel(20);
				player.getFoodData().setSaturation(20.0F);
			}
			serverLevel.playSound(
				null,
				livingEntity.getX(),
				livingEntity.getY(),
				livingEntity.getZ(),
				ModSounds.BOPI_LAOMAMA_JIGAZI,
				SoundSource.PLAYERS,
				1.2F,
				1.0F
			);
		}
		return result;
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
			Component.translatable("tooltip.mindcontroldog.scallion_wrap.eat").withStyle(ChatFormatting.GREEN)
		);
	}
}
