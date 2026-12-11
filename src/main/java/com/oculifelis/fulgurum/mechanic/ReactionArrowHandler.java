package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.damage.SharedDamage;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** A Reaction Arrow that hits a mob applies both elements of its reaction, so Fundamentum sets the reaction off. */
public final class ReactionArrowHandler {
    private ReactionArrowHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ReactionArrowHandler::onImpact);
    }

    private static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;
        if (!(arrow.level() instanceof ServerLevel level)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target) || target == arrow.getOwner()) return;
        ItemStack stack = arrow.getPickupItemStackOrigin();
        if (!stack.is(FulgurumItems.REACTION_ARROW.get())) return;
        ReactionEntry entry = FulgurumTables.reaction(FulgurumItems.reactionId(stack));
        if (entry == null) return;
        apply(level, arrow, target, entry);
    }

    /** Hurts {@code target} once for each element of the reaction that has an ampoule entry giving its damage type. */
    public static void apply(ServerLevel level, AbstractArrow arrow, LivingEntity target, ReactionEntry entry) {
        for (String element : entry.basinInputs()) {
            AmpouleEntry ampoule = null;
            for (AmpouleEntry a : FulgurumTables.allAmpoules()) {
                if (element.equals(a.element())) {
                    ampoule = a;
                    break;
                }
            }
            if (ampoule == null) continue;
            ResourceKey<DamageType> type = ResourceKey.create(Registries.DAMAGE_TYPE, ampoule.damageType());
            DamageSource source = SharedDamage.source(level, type, arrow, arrow.getOwner());
            target.invulnerableTime = 0;
            target.hurtServer(level, source, ampoule.splashDamage() * 0.5F);
        }
        target.invulnerableTime = 0;
    }
}
