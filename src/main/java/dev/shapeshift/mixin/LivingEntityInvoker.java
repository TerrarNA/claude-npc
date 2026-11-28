package dev.shapeshift.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.sound.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Открывает методы звуков, чтобы спрашивать их у шаблонных сущностей. */
@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {

	@Invoker("getHurtSound")
	SoundEvent shapeshift$hurtSound(DamageSource source);

	@Invoker("getDeathSound")
	SoundEvent shapeshift$deathSound();

	@Invoker("getFallSounds")
	LivingEntity.FallSounds shapeshift$fallSounds();
}
