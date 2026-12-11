package com.oculifelis.fulgurum.content;

import com.fundamentum.portal.PortalCrafting;
import com.fundamentum.portal.PortalRecipe;
import com.oculifelis.fulgurum.api.CradleTemperedEvent;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Portal Cradles: a basket of Reaction Shards thrown into a portal tempers every shard at once through the portal
 * crafting recipes, stays on this side and is pushed back out of the portal like any other portal craft. A placed
 * cradle beside a portal does the same on a rising redstone pulse. Mobs that pick a cradle up drop it at once.
 */
public final class PortalCradles {
    /** Storage cap; the rule {@code max_shards_per_cradle} picks how many of these a player may fill. */
    public static final int SLOTS = 8;

    private PortalCradles() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PortalCradles::onTravel);
        NeoForge.EVENT_BUS.addListener(PortalCradles::onEquip);
    }

    public static int maxShards() {
        return Math.max(1, Math.min(SLOTS, Rules.PORTAL_CRADLE.i("max_shards_per_cradle", 4)));
    }

    public static boolean isCradle(ItemStack stack) {
        return stack.is(FulgurumContent.PORTAL_CRADLE_ITEM.get());
    }

    /** A mutable copy of what the cradle stack holds. */
    public static List<ItemStack> contents(ItemStack cradle) {
        ItemContainerContents c = cradle.get(FulgurumComponents.CRADLE_CONTENTS.get());
        List<ItemStack> out = new ArrayList<>();
        if (c != null) c.nonEmptyItemCopyStream().forEach(out::add);
        return out;
    }

    public static void setContents(ItemStack cradle, List<ItemStack> items) {
        List<ItemStack> kept = items.stream().filter(s -> !s.isEmpty()).toList();
        if (kept.isEmpty()) cradle.remove(FulgurumComponents.CRADLE_CONTENTS.get());
        else cradle.set(FulgurumComponents.CRADLE_CONTENTS.get(), ItemContainerContents.fromItems(kept));
    }

    public static int shards(List<ItemStack> items) {
        return items.stream().filter(s -> s.is(FulgurumItems.REACTION_SHARD.get())).mapToInt(ItemStack::getCount).sum();
    }

    public static int cores(List<ItemStack> items) {
        return items.stream().filter(s -> s.is(FulgurumItems.TEMPERED_CORE.get())).mapToInt(ItemStack::getCount).sum();
    }

    /** True when the rules allow tempering for {@code dimension}. */
    public static boolean validDimension(ResourceKey<Level> dimension) {
        return Rules.PORTAL_CRADLE.list("valid_tempering_dimensions").contains(dimension.identifier().toString());
    }

    /**
     * Tempers every shard in {@code items} that a portal crafting recipe takes for {@code dimension}, in place.
     * Anything else (cores included) is left alone, so a second trip changes nothing. Returns how many cores were made.
     */
    public static int temper(ServerLevel level, List<ItemStack> items, ResourceKey<Level> dimension) {
        int made = 0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (!s.is(FulgurumItems.REACTION_SHARD.get())) continue;
            PortalRecipe recipe = recipeFor(level, s, dimension);
            if (recipe == null) continue;
            ItemStack out = recipe.craft(s, s.getCount() * Math.max(1, recipe.result().count()));
            if (out.isEmpty()) continue;
            if (out.is(FulgurumItems.TEMPERED_CORE.get())) {
                out.set(FulgurumComponents.TEMPERED.get(), true);
                out.set(FulgurumComponents.CRADLE_TEMPERED_IN.get(), dimension.identifier());
            }
            items.set(i, out);
            made += out.getCount();
        }
        return made;
    }

    private static @Nullable PortalRecipe recipeFor(ServerLevel level, ItemStack stack, ResourceKey<Level> dimension) {
        for (RecipeHolder<PortalRecipe> holder : level.getServer().getRecipeManager().recipeMap().byType(PortalCrafting.TYPE.get())) {
            PortalRecipe r = holder.value();
            if (!r.ingredient().test(stack)) continue;
            if (r.dimension().isPresent() && r.dimension().get() != dimension) continue;
            return r;
        }
        return null;
    }

    /**
     * Tempers the cradle stack for {@code dimension}. Returns the cores made (0 when the dimension is not allowed or
     * nothing changed). Posts {@link CradleTemperedEvent} when any core was made.
     */
    public static int temperStack(ServerLevel level, ItemStack cradle, ResourceKey<Level> dimension, Vec3 at,
                                  @Nullable Entity thrower) {
        if (!validDimension(dimension)) return 0;
        List<ItemStack> items = contents(cradle);
        Identifier firstReaction = items.stream().filter(s -> s.is(FulgurumItems.REACTION_SHARD.get()))
            .map(s -> s.get(FulgurumComponents.REACTION_ID.get())).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        int made = temper(level, items, dimension);
        if (made <= 0) return 0;
        setContents(cradle, items);
        cradle.set(FulgurumComponents.CRADLE_TEMPERED_IN.get(), dimension.identifier());
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.3, at.z, 32, 0.25, 0.25, 0.25, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 1.2F);
        NeoForge.EVENT_BUS.post(new CradleTemperedEvent(level, at, dimension, made, thrower));
        FulgurumLinks.cradleTempered(level, at, firstReaction, made, thrower);
        return made;
    }

    private static void onTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level)) return;
        ItemStack stack = item.getItem();
        if (!isCradle(stack) || shards(contents(stack)) <= 0) return;
        ResourceKey<Level> to = event.getDimension();
        if (!validDimension(to)) return;
        ItemStack copy = stack.copy();
        if (temperStack(level, copy, to, item.position(), item.getOwner()) <= 0) return;
        event.setCanceled(true);
        item.setItem(copy);
        item.setPortalCooldown();
        item.setDeltaMovement(pushOut(item, level.getBlockState(item.blockPosition())));
        item.setPickUpDelay(10);
    }

    /** Back the way the cradle came, across a standing portal's face; straight up out of a lying one. */
    static Vec3 pushOut(ItemEntity item, BlockState portal) {
        if (!portal.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) return new Vec3(0, 0.45, 0);
        Direction.Axis axis = portal.getValue(BlockStateProperties.HORIZONTAL_AXIS);
        Vec3 normal = axis == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        double side = -item.getDeltaMovement().dot(normal);
        Entity owner = item.getOwner();
        if (Math.abs(side) < 1.0E-3 && owner != null) side = owner.position().subtract(item.position()).dot(normal);
        if (Math.abs(side) < 1.0E-3) side = 1;
        return normal.scale(Math.signum(side) * 0.3).add(0, 0.25, 0);
    }

    /** The dimension a portal block next to {@code pos} leads to from {@code level}, or null when none touches it. */
    public static @Nullable ResourceKey<Level> portalBeside(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.is(Blocks.NETHER_PORTAL)) return level.dimension() == Level.NETHER ? Level.OVERWORLD : Level.NETHER;
            if (s.is(Blocks.END_PORTAL) || s.is(Blocks.END_GATEWAY)) {
                return level.dimension() == Level.END ? Level.OVERWORLD : Level.END;
            }
        }
        return null;
    }

    /** A mob that picks a cradle up drops it straight away, so piglins and zombies never walk off with one. */
    private static void onEquip(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (!(mob.level() instanceof ServerLevel level) || !isCradle(event.getTo())) return;
        EquipmentSlot slot = event.getSlot();
        ItemStack stack = mob.getItemBySlot(slot);
        if (!isCradle(stack)) return;
        mob.setItemSlot(slot, ItemStack.EMPTY);
        ItemEntity dropped = mob.spawnAtLocation(level, stack.copy());
        if (dropped != null) dropped.setPickUpDelay(40);
    }

    /** A dimension's name on cradle text: Nether, End, Raw for none, or the id. */
    public static Component dimensionName(@Nullable Identifier id) {
        if (id == null) return Component.translatable("cradle.fulgurum.raw");
        if (id.equals(Level.NETHER.identifier())) return Component.translatable("cradle.fulgurum.the_nether");
        if (id.equals(Level.END.identifier())) return Component.translatable("cradle.fulgurum.the_end");
        return Component.literal(id.toString());
    }

    /** Shared Jade and tooltip lines for a cradle's contents. */
    public static void describe(List<ItemStack> items, @Nullable Identifier temperedIn, Consumer<Component> out) {
        int max = maxShards();
        out.accept(Component.translatable("jade.fulgurum.cradle_shards", shards(items), max));
        out.accept(Component.translatable("jade.fulgurum.cradle_cores", cores(items), max));
        out.accept(Component.translatable("jade.fulgurum.cradle_tempered", dimensionName(temperedIn)));
    }
}
