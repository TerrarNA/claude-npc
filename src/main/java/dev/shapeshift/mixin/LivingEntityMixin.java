package dev.shapeshift.mixin;

import dev.shapeshift.MorphAttachments;
import dev.shapeshift.MorphForm;
import dev.shapeshift.MorphSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	/** Звук падения формы (на случай, если PlayerEntity не переопределяет метод). */
	@Inject(method = "getFallSounds", at = @At("HEAD"), cancellable = true, require = 0)
	private void shapeshift$fallSounds(CallbackInfoReturnable<LivingEntity.FallSounds> cir) {
		if ((Object) this instanceof PlayerEntity player) {
			MorphForm form = player.getAttached(MorphAttachments.FORM);
			if (form != null) {
				LivingEntity.FallSounds sounds = MorphSounds.fall(player, form);
				if (sounds != null) {
					cir.setReturnValue(sounds);
				}
			}
		}
	}
}
