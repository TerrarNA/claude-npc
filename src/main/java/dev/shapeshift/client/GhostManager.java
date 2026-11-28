package dev.shapeshift.client;

import dev.shapeshift.MorphAttachments;
import dev.shapeshift.MorphForm;
import dev.shapeshift.MorphParticles;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/**
 * Хранит «призрачные» копии сущностей, в которых превратились игроки, и спавнит частицы
 * для форм-частиц. Копии не добавляются в мир, их только тикают и рисуют вместо игрока.
 */
public final class GhostManager {

	private static final Map<UUID, Entity> GHOSTS = new HashMap<>();
	private static final Map<UUID, MorphForm> GHOST_FORMS = new HashMap<>();

	private static final EquipmentSlot[] VISIBLE_SLOTS = {
		EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	public static Entity get(UUID playerId) {
		return GHOSTS.get(playerId);
	}

	public static void tick(MinecraftClient client) {
		ClientWorld world = client.world;
		if (world == null) {
			GHOSTS.clear();
			GHOST_FORMS.clear();
			return;
		}

		Set<UUID> active = new HashSet<>();
		for (AbstractClientPlayerEntity player : world.getPlayers()) {
			MorphForm form = player.getAttached(MorphAttachments.FORM);
			if (form == null) {
				continue;
			}
			switch (form.kind()) {
				case ENTITY -> {
					active.add(player.getUuid());
					tickEntity(world, player, form);
				}
				case PARTICLE -> tickParticle(world, player, form);
				default -> {
				}
			}
		}

		GHOSTS.keySet().retainAll(active);
		GHOST_FORMS.keySet().retainAll(active);
	}

	private static void tickEntity(ClientWorld world, AbstractClientPlayerEntity player, MorphForm form) {
		UUID uuid = player.getUuid();
		Entity ghost = GHOSTS.get(uuid);

		if (ghost == null || !form.equals(GHOST_FORMS.get(uuid))) {
			EntityType<?> type = Registries.ENTITY_TYPE.get(form.id());
			ghost = type.create(world, SpawnReason.LOAD);
			if (ghost == null) {
				GHOSTS.remove(uuid);
				return;
			}
			ghost.setSilent(true);
			ghost.setNoGravity(true);
			if (ghost instanceof MobEntity mob) {
				mob.setAiDisabled(true);
			}
			ghost.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
			GHOSTS.put(uuid, ghost);
			GHOST_FORMS.put(uuid, form);
		}

		// Позиция: prev нужен, чтобы сущность сама посчитала анимацию ходьбы.
		ghost.prevX = ghost.getX();
		ghost.prevY = ghost.getY();
		ghost.prevZ = ghost.getZ();
		ghost.setPosition(player.getX(), player.getY(), player.getZ());
		ghost.setOnGround(player.isOnGround());

		try {
			ghost.tick();
		} catch (Throwable ignored) {
			// Некоторые сущности ожидают серверный мир или свои данные. Анимация просто не обновится.
		}

		// tick() мог сдвинуть позицию и повернуть тело по своей логике, возвращаем данные игрока.
		ghost.setPosition(player.getX(), player.getY(), player.getZ());
		ghost.setYaw(player.getYaw());
		ghost.prevYaw = player.prevYaw;
		ghost.setPitch(player.getPitch());
		ghost.prevPitch = player.prevPitch;

		// Состояние игрока, которое должно быть видно на форме.
		ghost.setSneaking(player.isSneaking());
		ghost.setSprinting(player.isSprinting());
		ghost.setInvisible(player.isInvisible());
		ghost.setFireTicks(player.getFireTicks());

		if (ghost instanceof LivingEntity living) {
			living.bodyYaw = player.bodyYaw;
			living.prevBodyYaw = player.prevBodyYaw;
			living.headYaw = player.headYaw;
			living.prevHeadYaw = player.prevHeadYaw;
			living.hurtTime = player.hurtTime;
			living.maxHurtTime = player.maxHurtTime;
			living.deathTime = player.deathTime;

			// Взмах руки: у мобов с руками (зомби, скелеты) и у атакующих анимаций.
			living.handSwinging = player.handSwinging;
			living.handSwingTicks = player.handSwingTicks;
			living.handSwingProgress = player.handSwingProgress;
			living.lastHandSwingProgress = player.lastHandSwingProgress;

			// Предметы в руках и броня видны на формах гуманоидов.
			for (EquipmentSlot slot : VISIBLE_SLOTS) {
				ItemStack wanted = player.getEquippedStack(slot);
				if (!ItemStack.areEqual(living.getEquippedStack(slot), wanted)) {
					living.equipStack(slot, wanted.copy());
				}
			}
		}
	}

	private static void tickParticle(ClientWorld world, AbstractClientPlayerEntity player, MorphForm form) {
		MorphParticles.effect(form).ifPresent(effect -> {
			for (int i = 0; i < 3; i++) {
				world.addParticle(effect, player.getParticleX(0.5), player.getRandomBodyY(), player.getParticleZ(0.5), 0, 0, 0);
			}
		});
	}

	private GhostManager() {
	}
}
