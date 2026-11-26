package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.api.SoulFire;
import com.fundamentum.creature.CreatureTypes;
import com.fundamentum.damage.Elements;
import com.fundamentum.damage.SharedDamage;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementEvents;
import com.fundamentum.port.FVanilla;
import com.fundamentum.slots.Slots;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.WardingCairnBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PrismAndBandHandler {
    private static final int GROUNDING_COOLDOWN_TICKS = 100;
    private static final Map<UUID, Long> GROUNDING_COOLDOWN = new ConcurrentHashMap<>();

    private PrismAndBandHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PrismAndBandHandler::onElementReaction);
        NeoForge.EVENT_BUS.addListener(PrismAndBandHandler::onIncomingDamage);
    }

    private static void onElementReaction(ElementEvents.Reaction event) {
        LivingEntity target = event.getTarget();
        Level level = target.level();
        if (level.isClientSide()) return;

        Identifier reactionId = event.getId();
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        if (entry == null) return;

        float amount = event.getAmount();

        // Apply nearest matching Warding Cairn in loaded chunks
        BlockPos pos = target.blockPosition();
        List<BlockPos> cairns = ChunkBlockIndex.CAIRNS.findWithin(level, pos, WardingCairnBlockEntity.MAX_QUERY_RADIUS);
        for (BlockPos cairnPos : cairns) {
            if (level.getBlockEntity(cairnPos) instanceof WardingCairnBlockEntity cairn
                && reactionId.equals(cairn.reactionId())
                && cairnPos.distSqr(pos) <= (double) cairn.effectiveRadius() * cairn.effectiveRadius()) {
                ReactionEntry.CairnRule rule = entry.cairn();
                boolean creatureMatch = rule.targetCreatures().isEmpty();
                for (String ct : rule.targetCreatures()) {
                    if (CreatureTypes.is(target, ct)) {
                        creatureMatch = true;
                        break;
                    }
                }
                if (creatureMatch) {
                    amount = (float) (amount * cairn.effectiveDamageMultiplier());
                }
                if (rule.extinguishAllies() && target.isOnFire()) {
                    target.clearFire();
                }
                break;
            }
        }

        // Apply attacker's Curios Reaction Prism
        Entity attackerEntity = event.getSource() != null ? event.getSource().getEntity() : null;
        if (attackerEntity instanceof LivingEntity attacker) {
            for (ItemStack worn : Slots.allWorn(attacker)) {
                if (!worn.is(FulgurumItems.REACTION_PRISM.get())) continue;
                Identifier prismReaction = FulgurumItems.reactionId(worn);
                if (!reactionId.equals(prismReaction)) continue;
                boolean tempered = Boolean.TRUE.equals(worn.get(FulgurumComponents.TEMPERED.get()));
                ReactionEntry.PrismRule prism = entry.prism();

                double mult = prism.damageMultiplier();
                if (tempered) mult = 1.0 + (mult - 1.0) * 1.5;
                if (!prism.bonusCreatureType().isBlank() && CreatureTypes.is(target, prism.bonusCreatureType())) {
                    mult += tempered ? 0.35 : 0.2;
                }
                amount = (float) (amount * mult);

                if (prism.igniteSoulFire()) {
                    SoulFire.ignite(target, tempered ? 100 : 60);
                }
                if (prism.healOnTrigger()) {
                    attacker.heal(tempered ? 2.0F : 1.0F);
                }
                if (prism.chainTargets() > 0 && event.getDepth() == 0 && level instanceof ServerLevel serverLevel) {
                    int maxTargets = tempered ? prism.chainTargets() + 1 : prism.chainTargets();
                    double r = prism.chainRadius();
                    List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        new AABB(target.blockPosition()).inflate(r),
                        e -> e != target && e != attacker && e.isAlive()
                    );
                    int hit = 0;
                    for (LivingEntity extra : nearby) {
                        if (hit >= maxTargets) break;
                        DamageSource chainSource = SharedDamage.source(level, SharedDamage.ARCANE, attacker);
                        FVanilla.hurt(extra, chainSource, Math.max(1.0F, amount * 0.35F));
                        hit++;
                    }
                }
                break;
            }
        }

        event.setAmount(amount);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Level level = victim.level();
        if (level.isClientSide()) return;

        Entity attackerEntity = event.getSource().getEntity();
        if (!(attackerEntity instanceof LivingEntity attacker) || attacker == victim) return;

        boolean hasBand = Slots.firstMatching(victim, s -> s.is(FulgurumItems.GROUNDING_BAND.get())).isPresent();
        if (!hasBand) return;

        long now = level.getGameTime();
        Long nextReady = GROUNDING_COOLDOWN.get(victim.getUUID());
        if (nextReady != null && now < nextReady) return;

        List<ElementAuras.Aura> auras = ElementAuras.get(victim);
        if (auras.isEmpty()) return;

        ElementAuras.Aura discharged = auras.get(0);
        ElementAuras.remove(victim, discharged);
        GROUNDING_COOLDOWN.put(victim.getUUID(), now + GROUNDING_COOLDOWN_TICKS);

        Elements.Element element = discharged.element().element();
        ResourceKey<DamageType> damageType = element != null ? SharedDamage.of(element) : SharedDamage.ELECTRIC;
        DamageSource dischargeSource = SharedDamage.source(level, damageType, victim);
        FVanilla.hurt(attacker, dischargeSource, 3.0F);
        event.setAmount(event.getAmount() * 0.85F);
    }
}
