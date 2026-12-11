package com.oculifelis.fulgurum.content;

import com.fundamentum.damage.SharedDamage;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementReactions;
import com.fundamentum.element.ElementRef;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Shatter Salts (week 21). A thin strip of salt that carries a reaction's lead element. The first hostile mob to step on
 * it breaks the strip and takes that element as an aura, with no damage; hostile mobs close by take it too. A mob that
 * already holds an aura the element reacts with takes a small hit instead, so the reaction fires. All numbers live in
 * the shatter_salts rule.
 */
public final class ShatterSalts {
    private ShatterSalts() {}

    private static final Rules R = Rules.SHATTER_SALTS;

    public static int auraTicks() {
        return Math.max(1, R.i("aura_duration_ticks", 100));
    }

    public static double splashRadius() {
        return Math.max(0.0, R.d("splash_radius_blocks", 1.0));
    }

    public static float directDamage() {
        return (float) Math.max(0.0, R.d("direct_damage", 0.0));
    }

    public static float triggerDamage() {
        return (float) Math.max(0.0, R.d("reaction_trigger_damage", 1.0));
    }

    public static boolean hostilesOnly() {
        return R.b("trigger_on_hostiles_only", true);
    }

    public static boolean waterWashesAway() {
        return R.b("water_washes_away", true);
    }

    public static boolean dispenserPlaceable() {
        return R.b("dispenser_placeable", true);
    }

    public static int checkInterval() {
        return Math.max(1, R.i("check_interval_ticks", 4));
    }

    /** The ampoule entry for a reaction's lead element (its first basin input), or null. */
    public static @Nullable AmpouleEntry element(@Nullable Identifier reaction) {
        ReactionEntry entry = FulgurumTables.reaction(reaction);
        if (entry == null || entry.basinInputs().isEmpty()) return null;
        String first = entry.basinInputs().get(0);
        for (AmpouleEntry a : FulgurumTables.allAmpoules()) {
            if (first.equals(a.element())) return a;
        }
        return null;
    }

    public static @Nullable AmpouleEntry element(ItemStack stack) {
        return element(stack.get(FulgurumComponents.REACTION_ID.get()));
    }

    /** True for a mob that sets a strip off: a hostile mob by default, never a player, a villager or a tame pet. */
    public static boolean triggers(LivingEntity e) {
        if (!e.isAlive() || e.isSpectator() || e instanceof Player) return false;
        if (e instanceof TamableAnimal t && t.isTame()) return false;
        return !hostilesOnly() || e instanceof Enemy;
    }

    /** Looks for a mob standing on the strip at {@code pos} and breaks it on the first one. True when it broke. */
    public static boolean tryTrigger(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ShatterSaltBlockEntity strip)) return false;
        AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 0.5, pos.getZ() + 1);
        List<LivingEntity> on = level.getEntitiesOfClass(LivingEntity.class, box, ShatterSalts::triggers);
        if (on.isEmpty()) return false;
        return shatter(level, pos, strip.reaction(), on.get(0));
    }

    /** Breaks the strip, then primes the mob that stepped on it and every other trigger mob in the splash radius. */
    public static boolean shatter(ServerLevel level, BlockPos pos, @Nullable Identifier reaction, LivingEntity first) {
        // remove first, so two mobs on one tick can never share a strip
        if (!level.getBlockState(pos).is(FulgurumContent.SHATTER_SALT.get()) || !level.removeBlock(pos, false)) return false;
        AmpouleEntry entry = element(reaction);
        if (entry == null) return true;
        ElementRef ref = ElementRef.parse(entry.element());
        ResourceKey<DamageType> type = ResourceKey.create(Registries.DAMAGE_TYPE, entry.damageType());
        DamageSource source = SharedDamage.source(level, type);
        double r = splashRadius();
        List<LivingEntity> hit = new java.util.ArrayList<>();
        hit.add(first);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(r),
                e -> e != first && triggers(e) && e.distanceTo(first) <= r)) {
            hit.add(e);
        }
        float trigger = triggerDamage();
        float direct = directDamage();
        int ticks = auraTicks();
        for (LivingEntity e : hit) {
            if (trigger > 0 && reacts(e, source)) {
                e.hurtServer(level, source, trigger);
            } else {
                ElementAuras.apply(e, ref, new ElementAuras.AuraDef(Optional.of(ref), 1.0F, ticks, 0.0F, 1, 0.0F), null);
            }
            if (direct > 0) e.hurtServer(level, source, direct);
        }
        level.sendParticles(new DustParticleOptions(entry.color(), 1.0F), pos.getX() + 0.5, pos.getY() + 0.1,
            pos.getZ() + 0.5, 16, 0.3, 0.05, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.7F, 1.5F);
        return true;
    }

    /** True when an element hit from {@code source} would set off a reaction with an aura the mob already holds. */
    private static boolean reacts(LivingEntity target, DamageSource source) {
        for (var e : ElementReactions.all()) {
            ElementReactions.Reaction rx = e.getValue();
            if (ElementRef.any(rx.trigger(), source) && ElementAuras.find(target, rx.aura()) != null) return true;
        }
        return false;
    }

    /** Dispensers lay a strip on the floor in front of them; the dispenser_placeable rule turns it off. */
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(FulgurumContent.SHATTER_SALT_ITEM.get(), new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                if (!dispenserPlaceable()) return super.execute(source, stack);
                Direction facing = source.state().getValue(DispenserBlock.FACING);
                BlockPos at = source.pos().relative(facing);
                ServerLevel level = source.level();
                var state = FulgurumContent.SHATTER_SALT.get().defaultBlockState();
                if (!level.getBlockState(at).canBeReplaced() || !state.canSurvive(level, at)) return super.execute(source, stack);
                level.setBlock(at, state, 3);
                if (level.getBlockEntity(at) instanceof ShatterSaltBlockEntity strip) {
                    strip.setReaction(stack.get(FulgurumComponents.REACTION_ID.get()));
                }
                level.playSound(null, at, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                stack.shrink(1);
                return stack;
            }
        }));
    }
}
