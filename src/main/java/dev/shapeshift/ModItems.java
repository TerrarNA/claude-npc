package dev.shapeshift;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModItems {

	public static final RegistryKey<Item> MORPH_WAND_KEY =
		RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Shapeshift.MOD_ID, "morph_wand"));

	public static final Item MORPH_WAND = Registry.register(
		Registries.ITEM,
		MORPH_WAND_KEY,
		new MorphWandItem(new Item.Settings().registryKey(MORPH_WAND_KEY).maxCount(1)));

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(MORPH_WAND));
	}

	private ModItems() {
	}
}
