package com.oculifelis.fulgurum.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * The element an Arc Fork or a Fulgurite Rod is tuned to (week 12). On a fork {@code charges} is 0; on a rod it counts
 * the matching catches left. {@code resonance} is set when the tune came from an element-tuned Campanile bell.
 */
public record ArcTune(Identifier element, int charges, boolean resonance) {
    public static final Codec<ArcTune> CODEC = RecordCodecBuilder.create(i -> i.group(
        Identifier.CODEC.fieldOf("element").forGetter(ArcTune::element),
        Codec.INT.optionalFieldOf("charges", 0).forGetter(ArcTune::charges),
        Codec.BOOL.optionalFieldOf("resonance", false).forGetter(ArcTune::resonance)
    ).apply(i, ArcTune::new));

    public static final StreamCodec<ByteBuf, ArcTune> STREAM_CODEC = StreamCodec.composite(
        Identifier.STREAM_CODEC, ArcTune::element,
        ByteBufCodecs.VAR_INT, ArcTune::charges,
        ByteBufCodecs.BOOL, ArcTune::resonance,
        ArcTune::new);

    public ArcTune withCharges(int left) {
        return new ArcTune(element, left, resonance);
    }
}
