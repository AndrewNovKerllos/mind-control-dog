package com.mindcontroldog.block;

import com.mindcontroldog.registry.ModBlocks;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Lightweight BlockEntity for the Gaokao Exam Paper ("高考试卷") block.
 * Stores the linked Guo Jianing entity UUID when generated in a cabin so right-clicking
 * the exam paper reliably reports that student's exact study progress.
 */
public class GaokaoPaperBlockEntity extends BlockEntity {
	@Nullable
	private UUID ownerGjnUuid;

	public GaokaoPaperBlockEntity(BlockPos pos, BlockState blockState) {
		super(ModBlocks.GAOKAO_PAPER_ENTITY, pos, blockState);
	}

	@Nullable
	public UUID getOwnerGjnUuid() {
		return this.ownerGjnUuid;
	}

	public void setOwnerGjnUuid(@Nullable UUID ownerGjnUuid) {
		this.ownerGjnUuid = ownerGjnUuid;
		this.setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("OwnerGjn", UUIDUtil.CODEC, this.ownerGjnUuid);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.ownerGjnUuid = input.read("OwnerGjn", UUIDUtil.CODEC).orElse(null);
	}
}
