package com.oculifelis.fulgurum.registry;

import com.mojang.serialization.Codec;
import com.oculifelis.fulgurum.Fulgurum;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FulgurumComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Fulgurum.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> REACTION_ID =
        COMPONENTS.registerComponentType("reaction_id", builder -> builder
            .persistent(Identifier.CODEC)
            .networkSynchronized(Identifier.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TEMPERED =
        COMPONENTS.registerComponentType("tempered", builder -> builder
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> SEASONING =
        COMPONENTS.registerComponentType("seasoning", builder -> builder
            .persistent(Identifier.CODEC)
            .networkSynchronized(Identifier.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> ELEMENT_ID =
        COMPONENTS.registerComponentType("element_id", builder -> builder
            .persistent(Identifier.CODEC)
            .networkSynchronized(Identifier.STREAM_CODEC));

    /** Purity grade of a Reaction Shard or Tempered Core: clouded, flawed or pure. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SHARD_GRADE =
        COMPONENTS.registerComponentType("shard_grade", builder -> builder
            .persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Where an Insulated Wire was first clicked: the stake the next click links from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> WIRE_ANCHOR =
        COMPONENTS.registerComponentType("wire_anchor", builder -> builder
            .persistent(net.minecraft.core.GlobalPos.CODEC)
            .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));

    /** What a Portal Cradle holds: up to four Reaction Shards or the Tempered Cores they became. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> CRADLE_CONTENTS =
        COMPONENTS.registerComponentType("cradle_contents", builder -> builder
            .persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
            .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC));

    /** The dimension a Portal Cradle last tempered its shards for. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> CRADLE_TEMPERED_IN =
        COMPONENTS.registerComponentType("cradle_tempered_in", builder -> builder
            .persistent(Identifier.CODEC)
            .networkSynchronized(Identifier.STREAM_CODEC));

    /** Week 11: charges left on a Tempered Core taken out of a Ward Gate Jamb part-used. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GATE_CHARGES =
        COMPONENTS.registerComponentType("gate_charges", builder -> builder
            .persistent(com.mojang.serialization.Codec.INT)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    /** Week 12: the element an Arc Fork or Fulgurite Rod is tuned to, with the rod's catches left. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.oculifelis.fulgurum.content.ArcTune>> ARC_TUNE =
        COMPONENTS.registerComponentType("arc_tune", builder -> builder
            .persistent(com.oculifelis.fulgurum.content.ArcTune.CODEC)
            .networkSynchronized(com.oculifelis.fulgurum.content.ArcTune.STREAM_CODEC));

    /** Week 13: the reactions printed on a Specimen Slip and who printed them. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.oculifelis.fulgurum.content.SlipRecord>> SLIP_RECORD =
        COMPONENTS.registerComponentType("recorded_reactions", builder -> builder
            .persistent(com.oculifelis.fulgurum.content.SlipRecord.CODEC)
            .networkSynchronized(com.oculifelis.fulgurum.content.SlipRecord.STREAM_CODEC));

    /** Week 14: the phase a Reaction Shard or Core was steeped in, e.g. fulgurum:night or perigee:full_brine. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.Identifier>> PHASE_TUNED =
        COMPONENTS.registerComponentType("phase_tuned", builder -> builder
            .persistent(net.minecraft.resources.Identifier.CODEC)
            .networkSynchronized(net.minecraft.resources.Identifier.STREAM_CODEC));

    /** Week 17: the Tempered Core set in a Core Locket. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> LOCKET_CORE =
        COMPONENTS.registerComponentType("locket_core", builder -> builder
            .persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
            .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC));

    /** Week 20: the Arc Compass tracking mode (0 shard sweep, 1 aura beacon, 2 storm front). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> COMPASS_MODE =
        COMPONENTS.registerComponentType("compass_mode", builder -> builder
            .persistent(com.mojang.serialization.Codec.INT)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    /** Week 25: whether an Assayer's Kit pulls matching specimens into its tubes. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> KIT_COLLECT =
        COMPONENTS.registerComponentType("kit_collect", builder -> builder
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL));

    private FulgurumComponents() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
