package com.torchdefense.registry;

import com.torchdefense.TorchDefenseMod;
import com.torchdefense.block.entity.DefenseTorchBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModBlockEntities {
    public static final BlockEntityType<DefenseTorchBlockEntity> DEFENSE_TORCH_BLOCK_ENTITY = Registry.register(
        Registries.BLOCK_ENTITY_TYPE,
        Identifier.of(TorchDefenseMod.MOD_ID, "defense_torch"),
        FabricBlockEntityTypeBuilder.create(DefenseTorchBlockEntity::new, ModBlocks.DEFENSE_TORCH).build()
    );

    private ModBlockEntities() {
    }

    public static void initialize() {
        TorchDefenseMod.LOGGER.info("Registering block entities for {}", TorchDefenseMod.MOD_ID);
    }
}
