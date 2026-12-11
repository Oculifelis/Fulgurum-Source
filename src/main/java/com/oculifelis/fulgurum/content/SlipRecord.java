package com.oculifelis.fulgurum.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.List;

/** What a stamped Specimen Slip records (week 13): reaction ids and the name of the player whose Fieldbook was pressed. */
public record SlipRecord(List<Identifier> reactions, String author) {
    public static final Codec<SlipRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
        Identifier.CODEC.listOf().fieldOf("reactions").forGetter(SlipRecord::reactions),
        Codec.STRING.optionalFieldOf("author", "").forGetter(SlipRecord::author)
    ).apply(i, SlipRecord::new));

    public static final StreamCodec<ByteBuf, SlipRecord> STREAM_CODEC = StreamCodec.composite(
        Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), SlipRecord::reactions,
        ByteBufCodecs.STRING_UTF8, SlipRecord::author,
        SlipRecord::new);

    public SlipRecord {
        reactions = List.copyOf(reactions);
        author = author == null ? "" : author;
    }
}
