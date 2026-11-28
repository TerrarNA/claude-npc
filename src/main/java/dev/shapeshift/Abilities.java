package dev.shapeshift;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;

/**
 * Способности формы. Вызывается каждый серверный тик, все проверки идемпотентны.
 * Какие сущности что умеют, задают теги в data/shapeshift/tags/entity_type.
 */
public final class Abilities {

	/** Последняя виденная форма игрока, чтобы пересчитать хитбокс при смене. */
	private static final Map<UUID, MorphForm> LAST_FORM = new HashMap<>();

	public static void tick(ServerPlayerEntity player) {
		MorphForm form = player.getAttached(MorphAttachments.FORM);

		if (!Objects.equals(LAST_FORM.get(player.getUuid()), form)) {
			if (form == null) {
				LAST_FORM.remove(player.getUuid());
			} else {
				LAST_FORM.put(player.getUuid(), form);
			}
			player.calculateDimensions();
		}

		EntityType<?> type = null;
		if (form != null && form.kind() == MorphForm.Kind.ENTITY) {
			type = Registries.ENTITY_TYPE.get(form.id());
		}

		// Полёт: включаем для летающих форм, выключаем у остальных (кроме креатива и наблюдателя).
		boolean wantFlight = player.isCreative() || player.isSpectator() || (type != null && type.isIn(ModTags.FLYERS));
		if (player.getAbilities().allowFlying != wantFlight) {
			player.getAbilities().allowFlying = wantFlight;
			if (!wantFlight) {
				player.getAbilities().flying = false;
			}
			player.sendAbilitiesUpdate();
		}

		if (type == null) {
			return;
		}

		if (type.isIn(ModTags.AQUATIC)) {
			if (player.isTouchingWater()) {
				player.setAir(player.getMaxAir());
				give(player, StatusEffects.DOLPHINS_GRACE, 0);
			} else {
				give(player, StatusEffects.SLOWNESS, 1);
			}
		}

		if (type.isIn(ModTags.GLIDERS)) {
			give(player, StatusEffects.SLOW_FALLING, 0);
		}

		if (type.isFireImmune()) {
			give(player, StatusEffects.FIRE_RESISTANCE, 0);
		}

		if (type.isIn(ModTags.CLIMBERS)) {
			player.fallDistance = 0;
		}

		// Голос моба раз в ~20 секунд.
		if (player.getRandom().nextInt(400) == 0) {
			SoundEvent sound = MorphSounds.ambient(player, form);
			if (sound != null) {
				float pitch = 1.0F + (player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.2F;
				player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
					sound, player.getSoundCategory(), 1.0F, pitch);
			}
		}
	}

	public static void forget(UUID playerId) {
		LAST_FORM.remove(playerId);
	}

	private static void give(ServerPlayerEntity player, RegistryEntry<StatusEffect> effect, int amplifier) {
		StatusEffectInstance current = player.getStatusEffect(effect);
		if (current == null || current.getDuration() < 10 || current.getAmplifier() != amplifier) {
			player.addStatusEffect(new StatusEffectInstance(effect, 40, amplifier, false, false, false));
		}
	}

	private Abilities() {
	}
}
