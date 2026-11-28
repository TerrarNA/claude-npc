package dev.shapeshift.client;

import dev.shapeshift.MorphForm;
import dev.shapeshift.MorphManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public final class MorphRenderer {

	/**
	 * Рисует форму вместо игрока.
	 *
	 * @return true, если обычный рендер игрока нужно отменить
	 */
	public static boolean render(EntityRenderDispatcher dispatcher, PlayerEntity player, MorphForm form,
								 double x, double y, double z, float tickDelta,
								 MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
		MinecraftClient client = MinecraftClient.getInstance();

		switch (form.kind()) {
			case ENTITY -> {
				Entity ghost = GhostManager.get(player.getUuid());
				if (ghost == null) {
					return false; // копия ещё не создана, показываем игрока
				}
				dispatcher.render(ghost, x, y, z, tickDelta, matrices, vertexConsumers, light);
				return true;
			}
			case BLOCK -> {
				BlockState state = MorphManager.blockState(form);
				matrices.push();
				matrices.translate(x - 0.5, y, z - 0.5);
				client.getBlockRenderManager().renderBlockAsEntity(state, matrices, vertexConsumers, light, OverlayTexture.DEFAULT_UV);
				matrices.pop();
				return true;
			}
			case ITEM -> {
				ItemStack stack = new ItemStack(Registries.ITEM.get(form.id()));
				float time = player.age + tickDelta;
				float bob = MathHelper.sin(time / 10.0F) * 0.1F + 0.1F;
				matrices.push();
				matrices.translate(x, y + 0.5 + bob, z);
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 4.0F));
				matrices.scale(2.0F, 2.0F, 2.0F);
				client.getItemRenderer().renderItem(stack, ModelTransformationMode.GROUND, light,
					OverlayTexture.DEFAULT_UV, matrices, vertexConsumers, player.getWorld(), player.getId());
				matrices.pop();
				return true;
			}
			case PARTICLE -> {
				return true; // игрок невидим, частицы спавнит GhostManager
			}
		}
		return false;
	}

	private MorphRenderer() {
	}
}
