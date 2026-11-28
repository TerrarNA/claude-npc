package dev.shapeshift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

/**
 * Текущая форма игрока: тип, идентификатор из реестра и необязательные данные.
 * Для блоков data хранит свойства состояния в виде "facing=east,half=top".
 */
public record MorphForm(Kind kind, Identifier id, String data) {

	public enum Kind implements StringIdentifiable {
		ENTITY("entity"),
		BLOCK("block"),
		ITEM("item"),
		PARTICLE("particle");

		public static final Codec<Kind> CODEC = StringIdentifiable.createCodec(Kind::values);

		private final String key;

		Kind(String key) {
			this.key = key;
		}

		@Override
		public String asString() {
			return key;
		}
	}

	public static final Codec<MorphForm> CODEC = RecordCodecBuilder.create(i -> i.group(
		Kind.CODEC.fieldOf("kind").forGetter(MorphForm::kind),
		Identifier.CODEC.fieldOf("id").forGetter(MorphForm::id),
		Codec.STRING.optionalFieldOf("data", "").forGetter(MorphForm::data)
	).apply(i, MorphForm::new));

	public static final PacketCodec<io.netty.buffer.ByteBuf, MorphForm> PACKET_CODEC = PacketCodecs.codec(CODEC);

	public MorphForm(Kind kind, Identifier id) {
		this(kind, id, "");
	}
}
