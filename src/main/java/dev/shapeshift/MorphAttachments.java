package dev.shapeshift;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

public final class MorphAttachments {

	/**
	 * Форма игрока. Сохраняется вместе с игроком и автоматически синхронизируется с клиентами
	 * (кастомные пакеты не нужны). Отсутствие значения = игрок в обычном облике.
	 */
	public static final AttachmentType<MorphForm> FORM = AttachmentRegistry.create(
		Identifier.of(Shapeshift.MOD_ID, "form"),
		builder -> builder
			.persistent(MorphForm.CODEC)
			.syncWith(MorphForm.PACKET_CODEC, AttachmentSyncPredicate.all())
	);

	/** Вызов нужен только чтобы класс загрузился и регистрация сработала. */
	public static void init() {
	}

	private MorphAttachments() {
	}
}
