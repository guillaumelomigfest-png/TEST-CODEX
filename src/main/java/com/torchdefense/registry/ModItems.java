package com.torchdefense.registry;

import com.torchdefense.TorchDefenseMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item DEFENSE_TORCH_ITEM = register(
        "defense_torch",
        new BlockItem(ModBlocks.DEFENSE_TORCH, new Item.Settings())
    );

    private ModItems() {
    }

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(DEFENSE_TORCH_ITEM));
        TorchDefenseMod.LOGGER.info("Registering items for {}", TorchDefenseMod.MOD_ID);
    }

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(TorchDefenseMod.MOD_ID, name), item);
    }
}
