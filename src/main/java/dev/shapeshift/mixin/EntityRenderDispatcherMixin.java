package dev.shapeshift.mixin;

import dev.shapeshift.MorphAttachments;
import dev.shapeshift.MorphForm;
import dev.shapeshift.client.MorphRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

	@Inject(
		method = "render(Lnet/minecraft/entity/Entity;DDDFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void shapeshift$renderMorph(Entity entity, double x, double y, double z, float tickDelta,
										MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
										CallbackInfo ci) {
		if (!(entity instanceof PlayerEntity player)) {
			return;
		}
		MorphForm form = player.getAttached(MorphAttachments.FORM);
		if (form == null) {
			return;
		}
		if (MorphRenderer.render((EntityRenderDispatcher) (Object) this, player, form,
			x, y, z, tickDelta, matrices, vertexConsumers, light)) {
			ci.cancel();
		}
	}
}
