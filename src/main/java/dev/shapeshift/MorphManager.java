package dev.shapeshift;

import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;

/** Общая логика смены формы: используется командой, палочкой и меню. */
public final class MorphManager {

	private static final Map<MorphForm, BlockState> STATE_CACHE = new ConcurrentHashMap<>();

	/** Применяет форму. Возвращает текст ошибки или null при успехе. */
	public static String apply(ServerPlayerEntity player, MorphForm.Kind kind, Identifier id, String data) {
		boolean usesData = kind == MorphForm.Kind.BLOCK || kind == MorphForm.Kind.PARTICLE;
		String cleanData = usesData && data != null ? data.trim() : "";
		String error = validate(kind, id, cleanData);
		if (error != null) {
			return error;
		}
		player.setAttached(MorphAttachments.FORM, new MorphForm(kind, id, cleanData));
		return null;
	}

	public static void clear(ServerPlayerEntity player) {
		player.removeAttached(MorphAttachments.FORM);
	}

	private static String validate(MorphForm.Kind kind, Identifier id, String data) {
		switch (kind) {
			case ENTITY -> {
				if (!Registries.ENTITY_TYPE.containsId(id)) return "Нет такой сущности: " + id;
				if (Registries.ENTITY_TYPE.get(id) == EntityType.PLAYER) return "Игрок уже игрок.";
			}
			case BLOCK -> {
				if (!Registries.BLOCK.containsId(id)) return "Нет такого блока: " + id;
				Block block = Registries.BLOCK.get(id);
				if (block.getDefaultState().isAir()) return "Воздухом стать нельзя.";
				try {
					parseState(block, data);
				} catch (IllegalArgumentException e) {
					return e.getMessage();
				}
			}
			case ITEM -> {
				if (!Registries.ITEM.containsId(id)) return "Нет такого предмета: " + id;
				if (Registries.ITEM.get(id) == Items.AIR) return "Воздухом стать нельзя.";
			}
			case PARTICLE -> {
				if (!Registries.PARTICLE_TYPE.containsId(id)) return "Нет такой частицы: " + id;
				try {
					MorphParticles.parse(id, data);
				} catch (IllegalArgumentException e) {
					return e.getMessage();
				}
			}
		}
		return null;
	}

	/** Состояние блока для формы-блока (с кэшем, вызывается каждый кадр на клиенте). */
	public static BlockState blockState(MorphForm form) {
		return STATE_CACHE.computeIfAbsent(form, f -> {
			Block block = Registries.BLOCK.get(f.id());
			try {
				return parseState(block, f.data());
			} catch (IllegalArgumentException e) {
				return block.getDefaultState();
			}
		});
	}

	public static BlockState parseState(Block block, String data) {
		BlockState state = block.getDefaultState();
		if (data == null || data.isBlank()) {
			return state;
		}
		for (String part : data.split(",")) {
			String[] kv = part.trim().split("=", 2);
			if (kv.length != 2) {
				throw new IllegalArgumentException("Неверный формат состояния: " + part.trim() + " (нужно ключ=значение)");
			}
			Property<?> property = block.getStateManager().getProperty(kv[0].trim());
			if (property == null) {
				throw new IllegalArgumentException("У блока нет свойства " + kv[0].trim());
			}
			state = withProperty(state, property, kv[1].trim());
		}
		return state;
	}

	private static <T extends Comparable<T>> BlockState withProperty(BlockState state, Property<T> property, String value) {
		Optional<T> parsed = property.parse(value);
		if (parsed.isEmpty()) {
			throw new IllegalArgumentException("Недопустимое значение " + value + " для " + property.getName());
		}
		return state.with(property, parsed.get());
	}

	/** Превращает состояние блока в строку "ключ=значение,..." для хранения в форме. */
	public static String stateToString(BlockState state) {
		StringJoiner joiner = new StringJoiner(",");
		for (Property<?> property : state.getBlock().getStateManager().getProperties()) {
			joiner.add(property.getName() + "=" + valueName(state, property));
		}
		return joiner.toString();
	}

	private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
		return property.name(state.get(property));
	}

	private MorphManager() {
	}
}
