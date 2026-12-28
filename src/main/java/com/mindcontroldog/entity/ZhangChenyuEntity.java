package com.mindcontroldog.entity;

import com.mindcontroldog.entity.ai.PickupDroppedItemGoal;
import com.mindcontroldog.entity.ai.StealAndFleeGoal;
import com.mindcontroldog.entity.ai.ZhangLowHealthFleeGoal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Entity "张宸宇" (Zhang Chenyu):
 * - 25 max health, neutral mob.
 * - Attack damage = 9.0, attack speed = vanilla Wooden Axe (0.8 hits/sec => 25 ticks per swing).
 * - Approaches players strictly within 30 blocks, randomly steals 1 item from their inventory
 *   (once — does not steal additional items from players afterward), and flees at least 30 blocks.
 * - Actively spots and picks up dropped items on the ground (up to 4 total items carried).
 * - Immediately counterattacks if hit while stealing, fleeing, or picking up items (while HP > 8).
 * - Actively duels Tan Zhan whenever within 20 blocks of each other.
 * - When health drops to 8.0 or below, broadcasts retreat chat message, abandons all combat,
 *   and flees from players, Tan Zhan, and hostile mobs.
 * - Actively targeted by hostile mobs (configured via HostileMobTargeting).
 */
public class ZhangChenyuEntity extends PathfinderMob {
	public static final double STEAL_RANGE = 30.0D;
	public static final double FLEE_SAFE_DISTANCE = 30.0D;
	public static final double RIVAL_RANGE = 20.0D;
	public static final float LOW_HEALTH_THRESHOLD = 8.0F;
	public static final float RETREAT_CHAT_THRESHOLD = 8.0F;

	// Vanilla Wooden Axe attack speed: 4.0 - 3.2 = 0.8 attacks/sec => 20 / 0.8 = 25 ticks per attack.
	public static final int WOODEN_AXE_ATTACK_INTERVAL = 25;

	private final List<ItemStack> stolenItems = new ArrayList<>();
	@Nullable
	private UUID fleeFromPlayerUuid;
	private int stealCooldownTicks;
	private boolean hasStolenItem;
	private boolean hasBroadcastRetreatChat;

	public ZhangChenyuEntity(EntityType<? extends ZhangChenyuEntity> entityType, Level level) {
		super(entityType, level);
		this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 25.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.31D)
			.add(Attributes.ATTACK_DAMAGE, 9.0D)
			.add(Attributes.FOLLOW_RANGE, 32.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new ZhangLowHealthFleeGoal(this, 1.38D));
		this.goalSelector.addGoal(2, new ZhangMeleeAttackGoal(this, 1.18D, true, WOODEN_AXE_ATTACK_INTERVAL));
		this.goalSelector.addGoal(3, new StealAndFleeGoal(this, 1.22D, 1.36D));
		this.goalSelector.addGoal(4, new PickupDroppedItemGoal(this, 1.15D));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new ZhangHurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new ZhangRivalTanZhanTargetGoal(this));
	}

	public boolean isLowHealthPanic() {
		return this.getHealth() <= LOW_HEALTH_THRESHOLD;
	}

	public boolean hasStolenItem() {
		return this.hasStolenItem || this.freeSlots() == 0;
	}

	public int freeSlots() {
		int remaining = 4;
		for (ItemStack stack : this.stolenItems) {
			remaining -= stack.getCount();
		}
		return Math.max(0, remaining);
	}

	public int getStealCooldownTicks() {
		return this.stealCooldownTicks;
	}

	public void setStealCooldownTicks(int ticks) {
		this.stealCooldownTicks = Math.max(0, ticks);
	}

	public void setFleeFromPlayer(@Nullable Player player) {
		this.fleeFromPlayerUuid = player != null ? player.getUUID() : null;
	}

	public void clearFleeFromPlayer() {
		this.fleeFromPlayerUuid = null;
	}

	@Nullable
	public Player getFleeFromPlayer() {
		if (this.fleeFromPlayerUuid == null) {
			return null;
		}
		if (this.level() instanceof ServerLevel serverLevel) {
			Entity entity = serverLevel.getEntity(this.fleeFromPlayerUuid);
			if (entity instanceof Player player) {
				return player;
			}
		}
		return null;
	}

	public static boolean hasStealableItem(Player player) {
		Inventory inv = player.getInventory();
		int limit = Math.min(Inventory.INVENTORY_SIZE, inv.getContainerSize());
		for (int i = 0; i < limit; i++) {
			if (!inv.getItem(i).isEmpty()) {
				return true;
			}
		}
		return !player.getOffhandItem().isEmpty();
	}

	/**
	 * Randomly steals 1 item from a non-empty slot in the player's inventory.
	 * The stolen item is held visually in offhand (preserving exact 9.0 mainhand attack damage)
	 * and returned as a drop when Zhang Chenyu dies.
	 */
	public boolean stealRandomItemFrom(ServerLevel level, Player player) {
		if (this.freeSlots() == 0) {
			return false;
		}
		Inventory inv = player.getInventory();
		int limit = Math.min(Inventory.INVENTORY_SIZE, inv.getContainerSize());
		List<Integer> nonEmptySlots = new ArrayList<>();
		for (int i = 0; i < limit; i++) {
			if (!inv.getItem(i).isEmpty()) {
				nonEmptySlots.add(i);
			}
		}

		ItemStack stolen;
		if (!nonEmptySlots.isEmpty()) {
			int chosenSlot = nonEmptySlots.get(this.random.nextInt(nonEmptySlots.size()));
			stolen = inv.removeItem(chosenSlot, 1);
		} else if (!player.getOffhandItem().isEmpty()) {
			stolen = player.getOffhandItem().split(1);
		} else {
			return false;
		}

		if (stolen.isEmpty()) {
			return false;
		}

		player.inventoryMenu.broadcastChanges();
		this.hasStolenItem = true;
		this.stolenItems.add(stolen.copy());
		this.setItemSlot(EquipmentSlot.OFFHAND, stolen.copy());
		this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
		this.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT);

		level.playSound(
			null,
			player.getX(),
			player.getY(),
			player.getZ(),
			SoundEvents.ITEM_PICKUP,
			SoundSource.HOSTILE,
			0.9F,
			1.35F
		);
		level.sendParticles(
			ParticleTypes.CRIT,
			player.getX(),
			player.getY() + 1.0D,
			player.getZ(),
			8,
			0.3D,
			0.3D,
			0.3D,
			0.05D
		);
		player.sendOverlayMessage(
			Component.translatable("message.mindcontroldog.zhang_chenyu.stole", stolen.getHoverName())
				.withStyle(ChatFormatting.GOLD)
		);
		return true;
	}

	/**
	 * Picks up a dropped ItemEntity from the ground, shows it in offhand (preserving exact 9.0
	 * mainhand attack damage), stores it for NBT persistence, and drops all collected items on death.
	 */
	public void pickUpGroundItem(ServerLevel level, ItemEntity itemEntity) {
		ItemStack stack = itemEntity.getItem();
		if (stack.isEmpty() || itemEntity.isRemoved()) {
			return;
		}
		int takeCount = Math.min(this.freeSlots(), stack.getCount());
		if (takeCount <= 0) {
			return;
		}
		ItemStack picked = stack.copyWithCount(takeCount);
		this.take(itemEntity, picked.getCount());
		if (takeCount == stack.getCount()) {
			itemEntity.discard();
		} else {
			itemEntity.setItem(stack.copyWithCount(stack.getCount() - takeCount));
		}

		this.stolenItems.add(picked);
		this.setItemSlot(EquipmentSlot.OFFHAND, picked.copy());
		this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
		this.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT);
		level.playSound(
			null,
			this.getX(),
			this.getY(),
			this.getZ(),
			SoundEvents.ITEM_PICKUP,
			SoundSource.NEUTRAL,
			0.8F,
			1.1F + this.random.nextFloat() * 0.25F
		);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (!hurt) {
			return false;
		}

		maybeBroadcastRetreatChat(level);

		if (this.isLowHealthPanic()) {
			this.setTarget(null);
			this.clearFleeFromPlayer();
			return true;
		}

		// Immediately counterattack if struck while stealing, fleeing, or wandering!
		Entity attacker = source.getEntity();
		if (attacker instanceof LivingEntity living
			&& living != this
			&& living.isAlive()
			&& !(living instanceof Player p && (p.isCreative() || p.isSpectator()))) {
			this.clearFleeFromPlayer();
			this.setTarget(living);
		}
		return true;
	}

	private void maybeBroadcastRetreatChat(ServerLevel level) {
		if (this.isAlive() && this.getHealth() > 0.0F && this.getHealth() <= RETREAT_CHAT_THRESHOLD) {
			if (!this.hasBroadcastRetreatChat) {
				this.hasBroadcastRetreatChat = true;
				level.getServer().getPlayerList().broadcastSystemMessage(
					Component.translatable("message.mindcontroldog.zhang_chenyu.retreat_chat"),
					false
				);
			}
		} else if (this.getHealth() > RETREAT_CHAT_THRESHOLD) {
			this.hasBroadcastRetreatChat = false;
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);

		if (this.freeSlots() == 0) {
			int remaining = 4;
			Iterator<ItemStack> iterator = this.stolenItems.iterator();
			while (iterator.hasNext()) {
				ItemStack stack = iterator.next();
				if (stack.getCount() > remaining) {
					this.spawnAtLocation(level, stack.split(stack.getCount() - remaining));
					if (stack.isEmpty()) {
						iterator.remove();
					}
					if (!this.stolenItems.isEmpty()) {
						this.setItemSlot(EquipmentSlot.OFFHAND, this.stolenItems.getLast().copy());
					}
				}
				remaining -= stack.getCount();
			}
		}

		if (this.stealCooldownTicks > 0) {
			this.stealCooldownTicks--;
		}

		maybeBroadcastRetreatChat(level);

		if (this.isLowHealthPanic() && this.getTarget() != null) {
			this.setTarget(null);
		}
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
		super.dropCustomDeathLoot(level, damageSource, recentlyHit);
		for (ItemStack stolen : this.stolenItems) {
			if (!stolen.isEmpty()) {
				this.spawnAtLocation(level, stolen.copy());
			}
		}
		this.stolenItems.clear();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("StealCooldown", this.stealCooldownTicks);
		output.putBoolean("HasStolenItem", this.hasStolenItem);
		output.putBoolean("HasBroadcastRetreatChat", this.hasBroadcastRetreatChat);
		if (!this.stolenItems.isEmpty()) {
			ValueOutput.TypedOutputList<ItemStack> list = output.list("StolenItems", ItemStack.CODEC);
			for (ItemStack stack : this.stolenItems) {
				if (!stack.isEmpty()) {
					list.add(stack);
				}
			}
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.stealCooldownTicks = input.getIntOr("StealCooldown", 0);
		this.hasStolenItem = input.getBooleanOr("HasStolenItem", false);
		this.hasBroadcastRetreatChat = input.getBooleanOr("HasBroadcastRetreatChat", false);
		this.stolenItems.clear();
		for (ItemStack stack : input.listOrEmpty("StolenItems", ItemStack.CODEC)) {
			if (!stack.isEmpty()) {
				this.stolenItems.add(stack);
			}
		}
		if (!this.stolenItems.isEmpty()) {
			this.setItemSlot(EquipmentSlot.OFFHAND, this.stolenItems.getLast().copy());
		}
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	private static final class ZhangMeleeAttackGoal extends MeleeAttackGoal {
		private final ZhangChenyuEntity zhang;

		ZhangMeleeAttackGoal(ZhangChenyuEntity zhang, double speed, boolean followEvenIfNotSeen, int attackInterval) {
			super(zhang, speed, followEvenIfNotSeen, attackInterval);
			this.zhang = zhang;
		}

		@Override
		public boolean canUse() {
			return !this.zhang.isLowHealthPanic() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !this.zhang.isLowHealthPanic() && super.canContinueToUse();
		}
	}

	private static final class ZhangHurtByTargetGoal extends HurtByTargetGoal {
		private final ZhangChenyuEntity zhang;

		ZhangHurtByTargetGoal(ZhangChenyuEntity zhang) {
			super(zhang);
			this.zhang = zhang;
		}

		@Override
		public boolean canUse() {
			return !this.zhang.isLowHealthPanic() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !this.zhang.isLowHealthPanic() && super.canContinueToUse();
		}
	}

	private static final class ZhangRivalTanZhanTargetGoal extends NearestAttackableTargetGoal<TanZhanEntity> {
		private final ZhangChenyuEntity zhang;

		ZhangRivalTanZhanTargetGoal(ZhangChenyuEntity zhang) {
			super(zhang, TanZhanEntity.class, 5, true, false, null);
			this.zhang = zhang;
			this.targetConditions.range(RIVAL_RANGE);
		}

		@Override
		public boolean canUse() {
			return !this.zhang.isLowHealthPanic() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !this.zhang.isLowHealthPanic()
				&& super.canContinueToUse()
				&& this.mob.getTarget() != null
				&& this.mob.distanceToSqr(this.mob.getTarget()) <= (RIVAL_RANGE + 8.0D) * (RIVAL_RANGE + 8.0D);
		}

		@Override
		protected double getFollowDistance() {
			return RIVAL_RANGE;
		}
	}
}
