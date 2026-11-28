package dev.shapeshift.client;

import dev.shapeshift.MorphAttachments;
import dev.shapeshift.MorphForm;
import dev.shapeshift.ModTags;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class ShapeshiftClient implements ClientModInitializer {

	private static KeyBinding menuKey;

	/** Последняя форма каждого игрока на клиенте: при смене пересчитываем хитбокс. */
	private static final Map<UUID, MorphForm> LAST_FORMS = new HashMap<>();

	@Override
	public void onInitializeClient() {
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.shapeshift.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.shapeshift"));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			GhostManager.tick(client);
			refreshDimensions(client);
			climb(client);
			while (menuKey.wasPressed()) {
				if (client.player != null && client.currentScreen == null) {
					client.setScreen(new MorphScreen());
				}
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			dev.shapeshift.MorphSounds.clear();
			LAST_FORMS.clear();
		});
	}

	/** Хитбокс игрока считается от формы, а форма приходит с сервера позже: догоняем здесь. */
	private static void refreshDimensions(MinecraftClient client) {
		ClientWorld world = client.world;
		if (world == null) {
			LAST_FORMS.clear();
			return;
		}
		for (AbstractClientPlayerEntity player : world.getPlayers()) {
			MorphForm form = player.getAttached(MorphAttachments.FORM);
			if (!Objects.equals(LAST_FORMS.get(player.getUuid()), form)) {
				if (form == null) {
					LAST_FORMS.remove(player.getUuid());
				} else {
					LAST_FORMS.put(player.getUuid(), form);
				}
				player.calculateDimensions();
			}
		}
	}

	/**
	 * Лазание по стенам для форм из тега climbers. Делается на клиенте, потому что движение
	 * игрока считает клиент, а сервер лишь проверяет его.
	 */
	private static void climb(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		MorphForm form = player.getAttached(MorphAttachments.FORM);
		if (form == null || form.kind() != MorphForm.Kind.ENTITY) {
			return;
		}
		EntityType<?> type = Registries.ENTITY_TYPE.get(form.id());
		if (!type.isIn(ModTags.CLIMBERS) || !player.horizontalCollision) {
			return;
		}

		Vec3d v = player.getVelocity();
		boolean wantsUp = client.options.forwardKey.isPressed() || client.options.jumpKey.isPressed();
		if (wantsUp) {
			player.setVelocity(v.x, 0.2, v.z);
		} else if (player.isSneaking()) {
			player.setVelocity(v.x, 0.0, v.z);
		}
	}
}
