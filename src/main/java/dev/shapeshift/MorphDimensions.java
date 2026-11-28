package dev.shapeshift;

import net.minecraft.entity.EntityDimensions;
import net.minecraft.registry.Registries;

/** Размеры хитбокса и высота глаз для каждой формы. */
public final class MorphDimensions {

	/** Ограничение, чтобы дракон не застревал в земле вместе с игроком. */
	private static final float MAX_WIDTH = 2.5F;
	private static final float MAX_HEIGHT = 3.5F;

	public static EntityDimensions of(MorphForm form) {
		EntityDimensions dims = switch (form.kind()) {
			case ENTITY -> Registries.ENTITY_TYPE.get(form.id()).getDimensions();
			case BLOCK -> EntityDimensions.fixed(0.98F, 0.98F).withEyeHeight(0.5F);
			case ITEM -> EntityDimensions.fixed(0.5F, 0.5F).withEyeHeight(0.25F);
			case PARTICLE -> EntityDimensions.fixed(0.3F, 0.3F).withEyeHeight(0.15F);
		};

		float k = Math.min(1.0F, Math.min(MAX_WIDTH / dims.width(), MAX_HEIGHT / dims.height()));
		if (k < 1.0F) {
			dims = EntityDimensions.changing(dims.width() * k, dims.height() * k).withEyeHeight(dims.eyeHeight() * k);
		}
		return dims;
	}

	private MorphDimensions() {
	}
}
