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

    private FulgurumComponents() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
