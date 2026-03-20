package com.torchdefense.block;

import com.torchdefense.block.entity.DefenseTorchBlockEntity;
import com.torchdefense.registry.ModBlockEntities;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.TorchBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class DefenseTorchBlock extends TorchBlock implements BlockEntityProvider {
    private static final int TEMP_DISABLE_TICKS = 200;

    public DefenseTorchBlock(ParticleEffect particle, Settings settings) {
        super(particle, settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DefenseTorchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) {
            return null;
        }

        if (type != ModBlockEntities.DEFENSE_TORCH_BLOCK_ENTITY) {
            return null;
        }

        return (tickWorld, tickPos, tickState, blockEntity) ->
            DefenseTorchBlockEntity.serverTick(tickWorld, tickPos, tickState, (DefenseTorchBlockEntity) blockEntity);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof DefenseTorchBlockEntity defenseTorchBlockEntity)) {
            return ActionResult.PASS;
        }

        if (!defenseTorchBlockEntity.isOwner(player)) {
            return ActionResult.PASS;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        if (defenseTorchBlockEntity.isTemporarilyDisabled()) {
            defenseTorchBlockEntity.enableNow();
        } else {
            defenseTorchBlockEntity.disableTemporarily(TEMP_DISABLE_TICKS);
        }

        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (world instanceof ServerWorld serverWorld) {
            serverWorld.createExplosion(
                null,
                pos.getX() + 0.5D,
                pos.getY() + 0.5D,
                pos.getZ() + 0.5D,
                1.5F,
                false,
                World.ExplosionSourceType.BLOCK
            );
        }

        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);

        if (world.isClient()) {
            return;
        }

        if (!(placer instanceof PlayerEntity player)) {
            return;
        }

        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof DefenseTorchBlockEntity defenseTorchBlockEntity) {
            defenseTorchBlockEntity.setOwnerUuid(player.getUuid());
        }
    }
}
