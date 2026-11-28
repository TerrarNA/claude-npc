package dev.shapeshift;

import dev.shapeshift.mixin.EntityInvoker;
import dev.shapeshift.mixin.LivingEntityInvoker;
import dev.shapeshift.mixin.MobEntityInvoker;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Звуки формы. Для каждого типа сущности создаётся «шаблон», которого нет в мире,
 * и у него спрашивается, какие звуки он издаёт. Отдельные кэши для клиента и сервера.
 */
public final class MorphSounds {

	private static final Map<EntityType<?>, Optional<Entity>> SERVER = new HashMap<>();
	private static final Map<EntityType<?>, Optional<Entity>> CLIENT = new HashMap<>();

	/** Перехват звука шаблона: вместо проигрывания в мире звук запоминается. */
	private static final ThreadLocal<Capture> CAPTURE = new ThreadLocal<>();

	private static final class Capture {
		final Entity entity;
		SoundEvent sound;
		float volume;
		float pitch;

		Capture(Entity entity) {
			this.entity = entity;
		}
	}

	@Nullable
	private static Entity template(World world, EntityType<?> type) {
		Map<EntityType<?>, Optional<Entity>> cache = world.isClient ? CLIENT : SERVER;
		Optional<Entity> cached = cache.get(type);
		// Шаблон привязан к миру, в котором создан (например, к измерению): при смене пересоздаём.
		if (cached != null && cached.isPresent() && cached.get().getWorld() != world) {
			cached = null;
		}
		if (cached == null) {
			Entity entity = null;
			try {
				entity = type.create(world, SpawnReason.LOAD);
			} catch (Throwable ignored) {
				// некоторые сущности не создаются без особого контекста: форма останется без звуков
			}
			if (entity != null) {
				entity.setSilent(false);
			}
			cached = Optional.ofNullable(entity);
			cache.put(type, cached);
		}
		return cached.orElse(null);
	}

	@Nullable
	private static Entity templateFor(PlayerEntity player, MorphForm form) {
		if (form.kind() != MorphForm.Kind.ENTITY) {
			return null;
		}
		return template(player.getWorld(), Registries.ENTITY_TYPE.get(form.id()));
	}

	@Nullable
	public static SoundEvent hurt(PlayerEntity player, MorphForm form, DamageSource source) {
		if (templateFor(player, form) instanceof LivingEntity living) {
			return ((LivingEntityInvoker) (Object) living).shapeshift$hurtSound(source);
		}
		return null;
	}

	@Nullable
	public static SoundEvent death(PlayerEntity player, MorphForm form) {
		if (templateFor(player, form) instanceof LivingEntity living) {
			return ((LivingEntityInvoker) (Object) living).shapeshift$deathSound();
		}
		return null;
	}

	/** Голос моба (мычание, хрюканье и т.п.); у не-мобов null. */
	@Nullable
	public static SoundEvent ambient(PlayerEntity player, MorphForm form) {
		if (templateFor(player, form) instanceof MobEntity mob) {
			return ((MobEntityInvoker) (Object) mob).shapeshift$ambientSound();
		}
		return null;
	}

	/** Звуки падения формы или null, если форма не сущность. */
	@Nullable
	public static LivingEntity.FallSounds fall(PlayerEntity player, MorphForm form) {
		if (templateFor(player, form) instanceof LivingEntity living) {
			return ((LivingEntityInvoker) (Object) living).shapeshift$fallSounds();
		}
		return null;
	}

	/**
	 * Шаг формы. Просим шаблон «сделать шаг» на месте игрока, перехватываем звук и проигрываем его
	 * от имени игрока (на сервере для остальных, на клиенте для себя).
	 *
	 * @return true, если обычный звук шага нужно отменить
	 */
	public static boolean step(PlayerEntity player, BlockPos pos, BlockState state) {
		MorphForm form = player.getAttached(MorphAttachments.FORM);
		if (form == null || form.kind() != MorphForm.Kind.ENTITY) {
			return false;
		}
		Entity template = templateFor(player, form);
		if (template == null) {
			return false;
		}

		template.setPosition(player.getX(), player.getY(), player.getZ());
		template.setOnGround(player.isOnGround());

		Capture capture = new Capture(template);
		CAPTURE.set(capture);
		try {
			((EntityInvoker) (Object) template).shapeshift$playStep(pos, state);
		} catch (Throwable ignored) {
			// шаблон не смог сделать шаг: молчим
		} finally {
			CAPTURE.remove();
		}

		if (capture.sound != null) {
			player.getWorld().playSound(player, player.getX(), player.getY(), player.getZ(),
				capture.sound, player.getSoundCategory(), capture.volume, capture.pitch);
		}
		return true;
	}

	/** Вызывается из миксина Entity.playSound: true, если звук забрал перехват. */
	public static boolean capture(Entity entity, SoundEvent sound, float volume, float pitch) {
		Capture capture = CAPTURE.get();
		if (capture == null || capture.entity != entity) {
			return false;
		}
		if (capture.sound == null) {
			capture.sound = sound;
			capture.volume = volume;
			capture.pitch = pitch;
		}
		return true;
	}

	public static void clear() {
		SERVER.clear();
		CLIENT.clear();
	}

	private MorphSounds() {
	}
}
