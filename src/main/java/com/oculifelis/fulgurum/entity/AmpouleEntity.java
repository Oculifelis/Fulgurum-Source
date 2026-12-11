package com.oculifelis.fulgurum.entity;

import com.fundamentum.damage.SharedDamage;
import com.fundamentum.api.SoulFire;
import com.fundamentum.port.FId;
import com.fundamentum.thrown.ThrownWeapon;
import com.fundamentum.unlock.Unlocks;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.Rules;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementReactions;
import com.fundamentum.element.ElementRef;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A thrown Elemental Ampoule or Reaction Phial. Both break on the first hit (entity or block, see Fundamentum's
 * {@link ThrownWeapon#breakApart}); the splash happens in {@link #onBreak}. An ampoule's element and numbers come from the
 * ampoules table by the stack's {@code element_id}; a phial reads its {@code reaction_id}.
 */
public class AmpouleEntity extends ThrownWeapon {
    private static final double PHIAL_RADIUS = 2.0;
    private static final float PHIAL_DAMAGE = 2.0F;
    private static final Identifier SOUL_REND = Identifier.fromNamespaceAndPath("fundamentum", "soul_rend");

    private boolean splashed;
    /** Set by a dispenser: its flight uses default stats, so the ampoule breaks on any hit by itself. */
    public boolean dispensed;

    public AmpouleEntity(EntityType<? extends AmpouleEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return FulgurumItems.ELEMENTAL_AMPOULE.get();
    }

    @Override
    protected void onBreak(ServerLevel level) {
        super.onBreak(level);
        if (this.splashed) return;
        this.splashed = true;
        ItemStack stack = getItem();
        if (stack.is(com.oculifelis.fulgurum.content.FulgurumContent.VITRIFIED_AMPOULE.get())) {
            splashPrimer(level, stack);
        } else if (stack.is(FulgurumItems.REACTION_PHIAL.get())) {
            splashPhial(level, stack.get(FulgurumComponents.REACTION_ID.get()));
        } else {
            AmpouleEntry entry = FulgurumTables.ampoule(stack.get(FulgurumComponents.ELEMENT_ID.get()));
            if (entry != null) splashAmpoule(level, entry);
        }
    }

    private void splashAmpoule(ServerLevel level, AmpouleEntry entry) {
        ResourceKey<DamageType> type = ResourceKey.create(Registries.DAMAGE_TYPE, entry.damageType());
        DamageSource source = SharedDamage.source(level, type, this, getOwner());
        for (LivingEntity target : targets(level, entry.splashRadius())) {
            target.hurtServer(level, source, entry.splashDamage());
        }
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY(), getZ(), 24, entry.splashRadius() * 0.3, 0.2, entry.splashRadius() * 0.3, 0.1);
        level.playSound(null, blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 0.8F, 1.1F);
        primeBasin(level, entry.element());
    }

    private void splashPhial(ServerLevel level, Identifier reaction) {
        DamageSource source = SharedDamage.source(level, SharedDamage.ARCANE, this, getOwner());
        boolean soul = SOUL_REND.equals(reaction);
        for (LivingEntity target : targets(level, PHIAL_RADIUS)) {
            target.hurtServer(level, source, PHIAL_DAMAGE);
            if (soul) {
                SoulFire.ignite(target, 100);
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
            }
        }
        level.sendParticles(soul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.ENCHANTED_HIT,
            getX(), getY(), getZ(), 20, 0.6, 0.3, 0.6, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 0.8F, 0.9F);
    }


    @Override
    protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hit) {
        if (this.dispensed && level() instanceof ServerLevel server) {
            breakApart(server);
            return;
        }
        super.onHitEntity(hit);
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult hit) {
        if (this.dispensed && level() instanceof ServerLevel server) {
            breakApart(server);
            return;
        }
        super.onHitBlock(hit);
    }

    /**
     * Vitrified Ampoule splash (week 07): puts the first element of the carried reaction on every mob in reach as an aura,
     * with no damage. A mob that already holds an aura this element reacts with takes a small hit of the element instead,
     * so the reaction fires and a Catcher Spire nearby can capture it. Allies and, with PvP off, players are skipped.
     */
    public void splashPrimer(ServerLevel level, ItemStack stack) {
        AmpouleEntry entry = com.oculifelis.fulgurum.content.VitrifiedAmpouleItem.element(stack);
        if (entry == null) return;
        Rules rules = Rules.AMPOULE_RULES;
        ElementRef ref = ElementRef.parse(entry.element());
        ResourceKey<DamageType> type = ResourceKey.create(Registries.DAMAGE_TYPE, entry.damageType());
        Entity owner = getOwner();
        DamageSource source = SharedDamage.source(level, type, this, owner);
        double radius = rules.d("splash_radius", 2.5);
        int duration = rules.i("aura_duration_ticks", 100);
        float trigger = (float) rules.d("reaction_trigger_damage", 1.0);
        float direct = (float) rules.d("direct_damage", 0.0);
        boolean react = rules.b("triggers_catcher_spire", true);
        boolean pvp = level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.PVP);
        for (LivingEntity target : targets(level, radius)) {
            if (owner != null && owner.isAlliedTo(target)) continue;
            if (!pvp && owner instanceof net.minecraft.world.entity.player.Player
                && target instanceof net.minecraft.world.entity.player.Player) continue;
            if (react && trigger > 0 && reacts(target, source)) {
                target.hurtServer(level, source, trigger);
            } else {
                ElementAuras.apply(target, ref, new ElementAuras.AuraDef(java.util.Optional.of(ref), 1.0F, duration, 0.0F, 1, 0.0F), null);
            }
            if (direct > 0) target.hurtServer(level, source, direct);
        }
        level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(entry.color(), 1.2F),
            getX(), getY(), getZ(), 24, radius * 0.3, 0.2, radius * 0.3, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 0.8F, 0.8F);
        primeBasin(level, entry.element());
    }

    /** True when an element hit from {@code source} would set off a reaction with an aura the target already holds. */
    private static boolean reacts(LivingEntity target, DamageSource source) {
        for (var e : ElementReactions.all()) {
            ElementReactions.Reaction r = e.getValue();
            if (ElementRef.any(r.trigger(), source) && ElementAuras.find(target, r.aura()) != null) return true;
        }
        return false;
    }

    private java.util.List<LivingEntity> targets(ServerLevel level, double radius) {
        AABB box = getBoundingBox().inflate(radius);
        double r2 = radius * radius;
        Entity owner = getOwner();
        return level.getEntitiesOfClass(LivingEntity.class, box,
            e -> e.isAlive() && e != owner && e.distanceToSqr(this) <= r2);
    }

    /** Primes or sets off the nearest Reaction Basin within about a block, the same as dropping in an element item. */
    private void primeBasin(ServerLevel level, String element) {
        if (element == null || element.isBlank()) return;
        BlockPos here = blockPosition();
        ReactionBasinBlockEntity best = null;
        double bestDist = 1.6 * 1.6;
        for (BlockPos p : BlockPos.betweenClosed(here.offset(-1, -1, -1), here.offset(1, 1, 1))) {
            if (level.getBlockEntity(p) instanceof ReactionBasinBlockEntity basin) {
                double d = Vec3.atCenterOf(p).distanceToSqr(position());
                if (d <= bestDist) {
                    bestDist = d;
                    best = basin;
                }
            }
        }
        if (best == null) return;
        BlockPos pos = best.getBlockPos();
        ItemStack result = best.introduceElement(element);
        if (result.isEmpty()) {
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
            return;
        }
        ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, result);
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.9F, 1.1F);
        Identifier made = FulgurumItems.reactionId(result);
        if (made != null && getOwner() instanceof ServerPlayer sp) {
            Unlocks.grant(sp, FId.of(Fulgurum.MODID, "reaction/" + made.getPath()));
        }
    }
}
