package dev.shapeshift;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Палочка превращений.
 * ЛКМ по мобу или игроку: стать им. ЛКМ по блоку: стать этим блоком (с его состоянием).
 * ПКМ с предметом в другой руке: стать этим предметом. ПКМ с пустой другой рукой: сброс.
 */
public class MorphWandItem extends Item {

	public MorphWandItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (world.isClient || !(user instanceof ServerPlayerEntity player)) {
			return ActionResult.SUCCESS;
		}

		ItemStack other = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
		if (other.isEmpty()) {
			MorphManager.clear(player);
			player.sendMessage(Text.literal("Ты снова обычный игрок."), true);
		} else {
			MorphForm form = new MorphForm(MorphForm.Kind.ITEM, Registries.ITEM.getId(other.getItem()));
			absorb(player, form);
		}
		return ActionResult.SUCCESS;
	}

	/** Применяет форму и сообщает результат в панель действий. */
	public static void absorb(ServerPlayerEntity player, MorphForm form) {
		String error = MorphManager.apply(player, form.kind(), form.id(), form.data());
		if (error != null) {
			player.sendMessage(Text.literal(error), true);
		} else {
			player.sendMessage(Text.literal("Ты теперь: " + form.kind().asString() + " " + form.id()), true);
		}
	}
}
