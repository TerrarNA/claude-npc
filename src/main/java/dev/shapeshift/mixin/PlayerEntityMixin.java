package dev.shapeshift.mixin;

import dev.shapeshift.MorphAttachments;
import dev.shapeshift.MorphDimensions;
import dev.shapeshift.MorphForm;
import dev.shapeshift.MorphSounds;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Подменяет хитбокс, высоту глаз и звуки игрока на параметры формы. Работает на клиенте и сервере. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

	@Inject(method = "getBaseDimensions", at = @At("HEAD"), cancellable = true)
	private void shapeshift$dimensions(EntityPose pose, CallbackInfoReturnable<EntityDimensions> cir) {
		MorphForm form = ((PlayerEntity) (Object) this).getAttached(MorphAttachments.FORM);
		if (form != null) {
			cir.setReturnValue(MorphDimensions.of(form));
		}
	}

	@Inject(method = "getHurtSound", at = @At("HEAD"), cancellable = true)
	private void shapeshift$hurtSound(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
		PlayerEntity self = (PlayerEntity) (Object) this;
		MorphForm form = self.getAttached(MorphAttachments.FORM);
		if (form != null && form.kind() == MorphForm.Kind.ENTITY) {
			cir.setReturnValue(MorphSounds.hurt(self, form, source));
		}
	}

	@Inject(method = "getDeathSound", at = @At("HEAD"), cancellable = true)
	private void shapeshift$deathSound(CallbackInfoReturnable<SoundEvent> cir) {
		PlayerEntity self = (PlayerEntity) (Object) this;
		MorphForm form = self.getAttached(MorphAttachments.FORM);
		if (form != null && form.kind() == MorphForm.Kind.ENTITY) {
			cir.setReturnValue(MorphSounds.death(self, form));
		}
	}

	/** require = 0: если метод у игрока не переопределён, сработает версия из EntityMixin. */
	@Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true, require = 0)
	private void shapeshift$step(BlockPos pos, BlockState state, CallbackInfo ci) {
		if (MorphSounds.step((PlayerEntity) (Object) this, pos, state)) {
			ci.cancel();
		}
	}

	@Inject(method = "getFallSounds", at = @At("HEAD"), cancellable = true, require = 0)
	private void shapeshift$fallSounds(CallbackInfoReturnable<LivingEntity.FallSounds> cir) {
		PlayerEntity self = (PlayerEntity) (Object) this;
		MorphForm form = self.getAttached(MorphAttachments.FORM);
		if (form != null) {
			LivingEntity.FallSounds sounds = MorphSounds.fall(self, form);
			if (sounds != null) {
				cir.setReturnValue(sounds);
			}
		}
	}
}
