package com.oculifelis.fulgurum.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Item tint source {@code fulgurum:reaction}. Reads the stack's reaction id and returns that
 * reaction's primary or secondary colour from the synced reactions table.
 */
public record ReactionTint(boolean secondary, int defaultColor) implements ItemTintSource {
    public static final MapCodec<ReactionTint> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.BOOL.optionalFieldOf("secondary", false).forGetter(ReactionTint::secondary),
        ExtraCodecs.RGB_COLOR_CODEC.optionalFieldOf("default", 0xFFFFFF).forGetter(ReactionTint::defaultColor)
    ).apply(i, ReactionTint::new));

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
        return ARGB.opaque(colorOf(id, secondary, defaultColor));
    }

    public static int colorOf(@Nullable Identifier id, boolean secondary, int fallback) {
        ReactionEntry entry = FulgurumTables.reaction(id);
        if (entry == null) return fallback;
        return secondary ? entry.secondaryColor() : entry.primaryColor();
    }

    @Override
    public MapCodec<ReactionTint> type() {
        return MAP_CODEC;
    }
}
