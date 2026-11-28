package dev.shapeshift;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class MorphCommand {

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
		dispatcher.register(CommandManager.literal("morph")
			.then(kind(MorphForm.Kind.ENTITY, Registries.ENTITY_TYPE))
			.then(kind(MorphForm.Kind.BLOCK, Registries.BLOCK))
			.then(kind(MorphForm.Kind.ITEM, Registries.ITEM))
			.then(kind(MorphForm.Kind.PARTICLE, Registries.PARTICLE_TYPE))
			.then(CommandManager.literal("reset").executes(ctx -> {
				ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
				MorphManager.clear(player);
				ctx.getSource().sendFeedback(() -> Text.literal("Ты снова обычный игрок."), false);
				return 1;
			})));
	}

	private static LiteralArgumentBuilder<ServerCommandSource> kind(MorphForm.Kind kind, Registry<?> registry) {
		RequiredArgumentBuilder<ServerCommandSource, Identifier> idArg =
			CommandManager.argument("id", IdentifierArgumentType.identifier());
		idArg.suggests((ctx, builder) -> CommandSource.suggestIdentifiers(registry.getIds(), builder));
		idArg.executes(ctx -> morph(ctx.getSource(), kind,
			IdentifierArgumentType.getIdentifier(ctx, "id"), ""));

		switch (kind) {
			// Состояние блока: /morph block minecraft:oak_stairs "facing=east,half=top"
			case BLOCK -> idArg.then(CommandManager.argument("data", StringArgumentType.string())
				.executes(ctx -> morph(ctx.getSource(), kind,
					IdentifierArgumentType.getIdentifier(ctx, "id"),
					StringArgumentType.getString(ctx, "data"))));
			// Параметры частицы JSON-ом: /morph particle minecraft:dust {color:[1.0,0.2,0.2],scale:2.0}
			case PARTICLE -> idArg.then(CommandManager.argument("data", StringArgumentType.greedyString())
				.executes(ctx -> morph(ctx.getSource(), kind,
					IdentifierArgumentType.getIdentifier(ctx, "id"),
					StringArgumentType.getString(ctx, "data"))));
			default -> {
			}
		}

		return CommandManager.literal(kind.asString()).then(idArg);
	}

	private static int morph(ServerCommandSource source, MorphForm.Kind kind, Identifier id, String data)
		throws CommandSyntaxException {
		ServerPlayerEntity player = source.getPlayerOrThrow();
		String error = MorphManager.apply(player, kind, id, data);
		if (error != null) {
			source.sendError(Text.literal(error));
			return 0;
		}
		source.sendFeedback(() -> Text.literal("Ты теперь: " + kind.asString() + " " + id), false);
		return 1;
	}

	private MorphCommand() {
	}
}
