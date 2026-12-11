package com.oculifelis.fulgurum.registry;

import com.fundamentum.thrown.ThrownStats;
import com.fundamentum.thrown.ThrownWeapons;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.entity.AmpouleEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FulgurumEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Fulgurum.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<AmpouleEntity>> AMPOULE = ENTITIES.register("ampoule",
        id -> EntityType.Builder.<AmpouleEntity>of(AmpouleEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
            .clientTrackingRange(6).updateInterval(1).noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    private FulgurumEntities() {}

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        // Base stats; data/fulgurum/fundamentum/thrown/*.json can change them.
        ThrownWeapons.register(Fulgurum.id("elemental_ampoule"), stats(1.35, 1.5));
        ThrownWeapons.register(Fulgurum.id("reaction_phial"), stats(1.4, 2.0));
        ThrownWeapons.register(Fulgurum.id("vitrified_ampoule"), stats(1.35, 0.0));
    }

    private static ThrownStats stats(double speed, double damage) {
        JsonObject o = new JsonObject();
        o.addProperty("throw_speed", speed);
        o.addProperty("gravity", 0.045);
        o.addProperty("pierce", 0);
        o.addProperty("damage", damage);
        o.addProperty("damage_multiplier", 1.0);
        o.addProperty("sticks_in_target", false);
        o.addProperty("breaks_on_hit", true);
        o.addProperty("consumable", true);
        o.addProperty("max_ticks", 120);
        return ThrownStats.DEFAULT.withJson(o);
    }
}
