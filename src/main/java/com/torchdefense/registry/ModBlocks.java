package com.torchdefense.registry;

import com.torchdefense.TorchDefenseMod;
import com.torchdefense.block.DefenseTorchBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModBlocks {
    public static final Block DEFENSE_TORCH = register(
        "defense_torch",
        new DefenseTorchBlock(ParticleTypes.FLAME, AbstractBlock.Settings.copy(Blocks.TORCH))
    );

    private ModBlocks() {
    }

    public static void initialize() {
        TorchDefenseMod.LOGGER.info("Registering blocks for {}", TorchDefenseMod.MOD_ID);
    }

    private static Block register(String name, Block block) {
        return Registry.register(Registries.BLOCK, Identifier.of(TorchDefenseMod.MOD_ID, name), block);
    }
}
