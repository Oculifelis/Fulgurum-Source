package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.Fulgurum;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FulgurumEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
        DeferredRegister.create(Registries.MOB_EFFECT, Fulgurum.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> SALT_SICKNESS =
        EFFECTS.register("salt_sickness", () -> new SaltSicknessEffect());

    private FulgurumEffects() {}

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
    }

    private static final class SaltSicknessEffect extends MobEffect {
        SaltSicknessEffect() {
            super(MobEffectCategory.HARMFUL, 0xC7BFA8);
        }
    }
}
