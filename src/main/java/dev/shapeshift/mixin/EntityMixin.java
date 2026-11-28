package dev.shapeshift.mixin;

import dev.shapeshift.MorphSounds;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

	/** Перехват звуков шаблонной сущности во время запроса шага. */
	@Inject(method = "playSound(Lnet/minecraft/sound/SoundEvent;FF)V", at = @At("HEAD"), cancellable = true)
	private void shapeshift$capture(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
		if (MorphSounds.capture((Entity) (Object) this, sound, volume, pitch)) {
			ci.cancel();
		}
	}

	/** Шаг игрока в форме моба звучит как шаг этого моба. */
	@Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true, require = 0)
	private void shapeshift$step(BlockPos pos, BlockState state, CallbackInfo ci) {
		if ((Object) this instanceof PlayerEntity player && MorphSounds.step(player, pos, state)) {
			ci.cancel();
		}
	}
}
