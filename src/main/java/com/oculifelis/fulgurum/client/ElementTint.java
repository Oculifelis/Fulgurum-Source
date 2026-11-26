package com.oculifelis.fulgurum.client;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Item tint source {@code fulgurum:element}: the ampoule colour named by the stack's element_id. */
public record ElementTint(int defaultColor) implements ItemTintSource {
    public static final MapCodec<ElementTint> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        ExtraCodecs.RGB_COLOR_CODEC.optionalFieldOf("default", 0xFFFFFF).forGetter(ElementTint::defaultColor)
    ).apply(i, ElementTint::new));

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        AmpouleEntry entry = FulgurumTables.ampoule(stack.get(FulgurumComponents.ELEMENT_ID.get()));
        return ARGB.opaque(entry == null ? defaultColor : entry.color());
    }

    @Override
    public MapCodec<ElementTint> type() {
        return MAP_CODEC;
    }
}
