package com.oculifelis.fulgurum.content;

import com.fundamentum.element.ElementEvents;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

/** Shared Warming Cairn rules: what thaws into what, which ice is never touched, and Hearth Shards caught from Melt. */
public final class Warming {
    public static final TagKey<Item> GRADED_SHARDS = TagKey.create(Registries.ITEM, Fulgurum.id("graded_shards"));

    private Warming() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(Warming::onReacted);
    }

    public static TagKey<Item> fuelTag() {
        return TagKey.create(Registries.ITEM, Identifier.parse(Rules.WARMING.s("fuel_tag", "fulgurum:warming_fuels")));
    }

    public static TagKey<Block> protectedIce() {
        return TagKey.create(Registries.BLOCK, Identifier.parse(Rules.WARMING.s("protected_ice_tag", "fulgurum:permanent_ice")));
    }

    /** The block this state thaws into, or null when it stays. Protected ice never thaws. */
    public static BlockState thawed(BlockState state) {
        if (state.isAir() || state.is(protectedIce())) return null;
        JsonElement map = Rules.WARMING.obj().get("thaw");
        if (!(map instanceof JsonObject o)) return null;
        JsonElement to = o.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        if (to == null || !to.isJsonPrimitive()) return null;
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse(to.getAsString()))
            .map(Block::defaultBlockState).orElse(null);
    }

    /** A Melt reaction near a Catcher Spire may leave a Hearth Shard behind. */
    private static void onReacted(ElementEvents.Reacted event) {
        LivingEntity target = event.getTarget();
        Level level = target.level();
        if (level.isClientSide()) return;
        List<String> ids = Rules.WARMING.list("melt_catch_reactions");
        if (!ids.isEmpty() && !ids.contains(event.getId().toString())) return;
        int radius = Rules.WARMING.i("melt_catch_radius", 8);
        BlockPos at = target.blockPosition();
        boolean spire = ChunkBlockIndex.SPIRES.findWithin(level, at, radius).stream()
            .anyMatch(p -> p.distSqr(at) <= (double) radius * radius);
        if (!spire || level.getRandom().nextDouble() >= Rules.WARMING.d("melt_catch_chance", 0.25)) return;
        ItemStack shard = ShardGradeHelper.setGrade(new ItemStack(FulgurumContent.HEARTH_SHARD.get()),
            ShardGradeHelper.roll(level, ShardGradeHelper.CATCHER_SPIRE));
        Containers.dropItemStack(level, target.getX(), target.getY() + 0.5, target.getZ(), shard);
    }

    /** Burn time a fuel stack gives: the base burn times the shard grade's multiplier. */
    public static int burnFor(ItemStack fuel) {
        return (int) Math.round(Rules.WARMING.d("base_burn_ticks", 18000)
            * ShardGradeHelper.cairnMultiplier(ShardGradeHelper.getGrade(fuel)));
    }
}
