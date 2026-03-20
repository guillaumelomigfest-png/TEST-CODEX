package com.torchdefense.block.entity;

import com.torchdefense.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class DefenseTorchBlockEntity extends BlockEntity {
    private static final double DETECTION_RADIUS = 4.0D;
    private static final int SHOT_COOLDOWN_TICKS = 100; // 5 seconds
    private static final int RAIN_SHOT_COOLDOWN_TICKS = 120; // slightly slower in rain
    private static final int WATER_DAMAGE_INTERVAL_TICKS = 10;
    private static final int MANUAL_DAMAGE_INTERVAL_TICKS = 40;
    private static final float FIREBALL_SPEED = 0.6F;

    private UUID ownerUuid;
    private int health = 20;
    private int cooldownTicks = 0;
    private int disabledTicks = 0;

    public DefenseTorchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEFENSE_TORCH_BLOCK_ENTITY, pos, state);
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, DefenseTorchBlockEntity blockEntity) {
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }

        if (blockEntity.health <= 0) {
            blockEntity.explodeAndRemove(serverWorld, pos);
            return;
        }

        blockEntity.handleSnowballImpacts(serverWorld, pos);
        if (blockEntity.health <= 0) {
            return;
        }

        blockEntity.handleWaterDamage(serverWorld, pos);
        if (blockEntity.health <= 0) {
            return;
        }

        blockEntity.handleManualDamage(serverWorld, pos);
        if (blockEntity.health <= 0) {
            return;
        }

        if (blockEntity.disabledTicks > 0) {
            blockEntity.disabledTicks--;
            blockEntity.markDirty();
            return;
        }

        if (blockEntity.cooldownTicks > 0) {
            blockEntity.cooldownTicks--;
            blockEntity.markDirty();
        }

        if (blockEntity.cooldownTicks > 0) {
            return;
        }

        LivingEntity target = blockEntity.findPriorityTarget(serverWorld, pos);
        if (target == null) {
            return;
        }

        if (blockEntity.launchSmallFireball(serverWorld, pos, target)) {
            blockEntity.cooldownTicks = blockEntity.getCurrentShotCooldown(serverWorld, pos);
            blockEntity.markDirty();
        }
    }

    private LivingEntity findPriorityTarget(ServerWorld world, BlockPos pos) {
        List<PlayerEntity> enemyPlayers = findEnemyPlayers(world, pos, DETECTION_RADIUS);
        if (!enemyPlayers.isEmpty()) {
            return enemyPlayers.stream()
                .min(Comparator.comparingDouble(player -> player.squaredDistanceTo(pos.toCenterPos())))
                .orElse(null);
        }

        List<HostileEntity> hostileMobs = findHostileMobs(world, pos, DETECTION_RADIUS);
        if (!hostileMobs.isEmpty()) {
            return hostileMobs.stream()
                .min(Comparator.comparingDouble(mob -> mob.squaredDistanceTo(pos.toCenterPos())))
                .orElse(null);
        }

        return null;
    }

    private int getCurrentShotCooldown(ServerWorld world, BlockPos pos) {
        return world.hasRain(pos) ? RAIN_SHOT_COOLDOWN_TICKS : SHOT_COOLDOWN_TICKS;
    }

    private boolean launchSmallFireball(ServerWorld world, BlockPos pos, LivingEntity target) {
        SmallFireballEntity fireball = EntityType.SMALL_FIREBALL.create(world);
        if (fireball == null) {
            return false;
        }

        Vec3d origin = pos.toCenterPos().add(0.0D, 0.35D, 0.0D);
        Vec3d targetEyePos = target.getEyePos();
        Vec3d delta = targetEyePos.subtract(origin);
        if (delta.lengthSquared() <= 0.0001D) {
            return false;
        }

        Vec3d direction = delta.normalize();

        fireball.setPosition(origin.x, origin.y, origin.z);
        fireball.setVelocity(direction.x, direction.y, direction.z, FIREBALL_SPEED, 0.0F);

        return world.spawnEntity(fireball);
    }

    private void handleSnowballImpacts(ServerWorld world, BlockPos pos) {
        Box blockBox = new Box(pos);
        List<SnowballEntity> snowballs = world.getEntitiesByClass(
            SnowballEntity.class,
            blockBox.expand(0.75D),
            snowball -> !snowball.isRemoved()
        );

        for (SnowballEntity snowball : snowballs) {
            if (!snowball.getBoundingBox().intersects(blockBox)) {
                continue;
            }

            snowball.discard();
            setHealth(health - 1);

            if (health <= 0) {
                return;
            }
        }
    }

    private void handleWaterDamage(ServerWorld world, BlockPos pos) {
        if (world.getTime() % WATER_DAMAGE_INTERVAL_TICKS != 0L) {
            return;
        }

        if (!isTouchingWater(world, pos)) {
            return;
        }

        setHealth(health - 1);
    }

    private void handleManualDamage(ServerWorld world, BlockPos pos) {
        if (world.getTime() % MANUAL_DAMAGE_INTERVAL_TICKS != 0L) {
            return;
        }

        Box blockBox = new Box(pos);
        List<LivingEntity> meleeEntities = world.getEntitiesByClass(
            LivingEntity.class,
            blockBox.expand(0.8D),
            entity -> entity.isAlive()
                && (!(entity instanceof PlayerEntity player) || ownerUuid == null || !ownerUuid.equals(player.getUuid()))
        );

        for (LivingEntity entity : meleeEntities) {
            if (!entity.getBoundingBox().intersects(blockBox)) {
                continue;
            }

            setHealth(health - 1);
            return;
        }
    }

    private boolean isTouchingWater(World world, BlockPos pos) {
        if (world.getFluidState(pos).isOf(Fluids.WATER)) {
            return true;
        }

        for (Direction direction : Direction.values()) {
            if (world.getFluidState(pos.offset(direction)).isOf(Fluids.WATER)) {
                return true;
            }
        }

        return false;
    }

    private List<PlayerEntity> findEnemyPlayers(World world, BlockPos pos, double radius) {
        Box detectionBox = new Box(pos).expand(radius);

        return world.getEntitiesByClass(
            PlayerEntity.class,
            detectionBox,
            player -> player.isAlive()
                && !player.isSpectator()
                && (ownerUuid == null || !ownerUuid.equals(player.getUuid()))
        );
    }

    private List<HostileEntity> findHostileMobs(World world, BlockPos pos, double radius) {
        Box detectionBox = new Box(pos).expand(radius);

        return world.getEntitiesByClass(
            HostileEntity.class,
            detectionBox,
            HostileEntity::isAlive
        );
    }

    private void explodeAndRemove(ServerWorld world, BlockPos pos) {
        if (!world.getBlockState(pos).isAir()) {
            world.createExplosion(
                null,
                pos.getX() + 0.5D,
                pos.getY() + 0.5D,
                pos.getZ() + 0.5D,
                1.5F,
                false,
                World.ExplosionSourceType.BLOCK
            );
            world.removeBlock(pos, false);
        }
    }


    public boolean isOwner(PlayerEntity player) {
        return ownerUuid != null && ownerUuid.equals(player.getUuid());
    }

    public boolean isTemporarilyDisabled() {
        return disabledTicks > 0;
    }

    public void disableTemporarily(int ticks) {
        disabledTicks = Math.max(disabledTicks, ticks);
        markDirty();
    }

    public void enableNow() {
        disabledTicks = 0;
        markDirty();
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
        markDirty();
    }

    public int getHealth() {
        return health;
    }

    public void setHealth(int health) {
        this.health = Math.max(health, 0);
        markDirty();

        if (this.health <= 0 && world instanceof ServerWorld serverWorld) {
            explodeAndRemove(serverWorld, pos);
        }
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public void setCooldownTicks(int cooldownTicks) {
        this.cooldownTicks = cooldownTicks;
        markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);

        if (ownerUuid != null) {
            nbt.putUuid("ownerUuid", ownerUuid);
        }

        nbt.putInt("health", health);
        nbt.putInt("cooldownTicks", cooldownTicks);
        nbt.putInt("disabledTicks", disabledTicks);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);

        ownerUuid = nbt.containsUuid("ownerUuid") ? nbt.getUuid("ownerUuid") : null;
        health = nbt.contains("health") ? nbt.getInt("health") : 20;
        cooldownTicks = nbt.contains("cooldownTicks") ? nbt.getInt("cooldownTicks") : 0;
        disabledTicks = nbt.contains("disabledTicks") ? nbt.getInt("disabledTicks") : 0;
    }
}
