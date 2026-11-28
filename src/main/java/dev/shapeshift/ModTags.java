package dev.shapeshift;

import net.minecraft.entity.EntityType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

/**
 * Теги сущностей, определяющие способности формы. Редактируются датапаком:
 * data/shapeshift/tags/entity_type/*.json. Моды могут добавлять свои сущности.
 */
public final class ModTags {

	public static final TagKey<EntityType<?>> FLYERS = of("flyers");
	public static final TagKey<EntityType<?>> GLIDERS = of("gliders");
	public static final TagKey<EntityType<?>> CLIMBERS = of("climbers");
	public static final TagKey<EntityType<?>> AQUATIC = of("aquatic");

	private static TagKey<EntityType<?>> of(String name) {
		return TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(Shapeshift.MOD_ID, name));
	}

	private ModTags() {
	}
}
