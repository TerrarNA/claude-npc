package dev.shapeshift;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;

public class Shapeshift implements ModInitializer {

	public static final String MOD_ID = "shapeshift";

	@Override
	public void onInitialize() {
		MorphAttachments.init();
		ModItems.init();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			MorphCommand.register(dispatcher));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				Abilities.tick(player);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Abilities.forget(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MorphSounds.clear());

		// Поглощение: ЛКМ палочкой по сущности.
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!player.getStackInHand(hand).isOf(ModItems.MORPH_WAND)) {
				return ActionResult.PASS;
			}
			if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
				MorphForm form;
				if (entity instanceof PlayerEntity other) {
					form = other.getAttached(MorphAttachments.FORM);
				} else {
					form = new MorphForm(MorphForm.Kind.ENTITY, Registries.ENTITY_TYPE.getId(entity.getType()));
				}
				if (form == null) {
					serverPlayer.sendMessage(Text.literal("У этого игрока нет формы."), true);
				} else {
					MorphWandItem.absorb(serverPlayer, form);
				}
			}
			return ActionResult.SUCCESS;
		});

		// Поглощение: ЛКМ палочкой по блоку (блок при этом не ломается).
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
			if (!player.getStackInHand(hand).isOf(ModItems.MORPH_WAND)) {
				return ActionResult.PASS;
			}
			if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
				BlockState state = world.getBlockState(pos);
				if (state.isAir()) {
					return ActionResult.SUCCESS;
				}
				MorphWandItem.absorb(serverPlayer, new MorphForm(
					MorphForm.Kind.BLOCK,
					Registries.BLOCK.getId(state.getBlock()),
					MorphManager.stateToString(state)));
			}
			return ActionResult.SUCCESS;
		});
	}
}
