package com.torchdefense;

import com.torchdefense.registry.ModBlockEntities;
import com.torchdefense.registry.ModBlocks;
import com.torchdefense.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TorchDefenseMod implements ModInitializer {
    public static final String MOD_ID = "torchdefense";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.initialize();
        ModItems.initialize();
        ModBlockEntities.initialize();

        LOGGER.info("Torch Defense initialized.");
    }
}
