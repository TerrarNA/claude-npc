package dev.shapeshift;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Частицы с параметрами. Параметры задаются так же, как поля частицы в ванильной команде /particle,
 * но в виде JSON-объекта без поля type, например:
 * {color:[1.0,0.2,0.2],scale:2.0} для minecraft:dust или {block_state:"minecraft:stone"} для minecraft:block.
 */
public final class MorphParticles {

	private static final Map<MorphForm, Optional<ParticleEffect>> CACHE = new ConcurrentHashMap<>();

	/** Разбирает частицу или бросает IllegalArgumentException с понятным текстом. */
	public static ParticleEffect parse(Identifier id, String data) {
		ParticleType<?> type = Registries.PARTICLE_TYPE.get(id);

		if (data == null || data.isBlank()) {
			if (type instanceof SimpleParticleType simple) {
				return simple;
			}
			throw new IllegalArgumentException(
				"Этой частице нужны параметры в виде JSON, например для dust: {color:[1.0,0.2,0.2],scale:2.0}");
		}

		JsonElement json;
		try {
			json = JsonParser.parseString(data);
		} catch (JsonParseException e) {
			throw new IllegalArgumentException("Неверный JSON параметров частицы.");
		}
		if (!json.isJsonObject()) {
			throw new IllegalArgumentException("Параметры частицы должны быть объектом {...}.");
		}

		JsonObject object = json.getAsJsonObject().deepCopy();
		object.addProperty("type", id.toString());

		DataResult<ParticleEffect> result = ParticleTypes.TYPE_CODEC.parse(JsonOps.INSTANCE, object);
		Optional<ParticleEffect> effect = result.result();
		if (effect.isEmpty()) {
			String message = result.error().map(DataResult.Error::message).orElse("неизвестная ошибка");
			throw new IllegalArgumentException("Не удалось разобрать частицу: " + message);
		}
		return effect.get();
	}

	/** Эффект для формы (с кэшем, вызывается каждый тик на клиенте). Пусто, если форма некорректна. */
	public static Optional<ParticleEffect> effect(MorphForm form) {
		return CACHE.computeIfAbsent(form, f -> {
			try {
				return Optional.of(parse(f.id(), f.data()));
			} catch (IllegalArgumentException e) {
				return Optional.empty();
			}
		});
	}

	private MorphParticles() {
	}
}
