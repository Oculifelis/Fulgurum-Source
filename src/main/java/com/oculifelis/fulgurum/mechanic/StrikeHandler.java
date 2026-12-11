package com.oculifelis.fulgurum.mechanic;

import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.StrikeRule;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.Optional;

/** Lightning that lands on strike ground near a Catcher Spire fuses a fulgurite vein and pays one shard. */
public final class StrikeHandler {
    private StrikeHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(StrikeHandler::onJoin);
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (StrikeRule rule : FulgurumTables.STRIKES.entries().values()) {
            if (strike(level, bolt.blockPosition(), rule)) break;
        }
    }

    /** Runs one strike rule at {@code at}; false when it did not apply. */
    public static boolean strike(ServerLevel level, BlockPos at, StrikeRule rule) {
        BlockPos spirePos = null;
        CatcherSpireBlockEntity spire = null;
        for (BlockPos p : ChunkBlockIndex.SPIRES.findWithin(level, at, rule.spireRadius())) {
            if (level.getBlockEntity(p) instanceof CatcherSpireBlockEntity s) {
                spirePos = p;
                spire = s;
                break;
            }
        }
        if (spire == null) return false;

        TagKey<Block> groundTag = TagKey.create(Registries.BLOCK, Identifier.parse(rule.ground()));
        TagKey<Block> replaceTag = TagKey.create(Registries.BLOCK, Identifier.parse(rule.replaceable()));
        Block vein = BuiltInRegistries.BLOCK.getValue(Identifier.parse(rule.veinBlock()));
        if (vein == null || vein == Blocks.AIR) return false;

        BlockPos ground = null;
        for (int i = 0; i <= 4; i++) {
            BlockPos p = at.below(i);
            BlockState state = level.getBlockState(p);
            if (state.isAir() || state.getBlock() instanceof LightningRodBlock) continue;
            if (state.is(groundTag)) ground = p;
            break;
        }
        if (ground == null) return false;

        int depth = rule.minDepth() + level.getRandom().nextInt(rule.maxDepth() - rule.minDepth() + 1);
        int made = 0;
        for (int i = 0; i < depth; i++) {
            BlockPos p = ground.below(i);
            if (!level.getBlockState(p).is(replaceTag)) break;
            level.setBlock(p, vein.defaultBlockState(), 3);
            made++;
        }
        if (made == 0) return false;

        Identifier reaction = Identifier.parse(rule.reaction());
        deliver(level, spire, spirePos, reaction);

        if (rule.basinRadius() > 0) basinBonus(level, spire, ground, rule);
        level.playSound(null, ground, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 0.8F);
        return true;
    }

    private static void deliver(ServerLevel level, CatcherSpireBlockEntity spire, BlockPos spirePos, Identifier reaction) {
        if (spire.tryCapture(reaction)) return;
        drop(level, spirePos.above(), com.oculifelis.fulgurum.api.ShardGradeHelper.setGrade(FulgurumItems.createShard(reaction, 1),
            com.oculifelis.fulgurum.api.ShardGradeHelper.roll(level, com.oculifelis.fulgurum.api.ShardGradeHelper.CATCHER_SPIRE)));
    }

    private static void drop(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, stack);
        level.addFreshEntity(item);
    }

    /** A primed basin near the strike reacts its element with the bolt for one extra shard. */
    private static void basinBonus(ServerLevel level, CatcherSpireBlockEntity spire, BlockPos ground,
                                   StrikeRule rule) {
        int r = rule.basinRadius();
        for (BlockPos p : BlockPos.betweenClosed(ground.offset(-r, -r, -r), ground.offset(r, r, r))) {
            if (!(level.getBlockEntity(p) instanceof ReactionBasinBlockEntity basin)) continue;
            String primed = basin.primedElement();
            if (primed.isBlank() || primed.equals(rule.basinElement()) || basin.hasHeldItem()) continue;
            Optional<?> match = FulgurumTables.findReactionForElements(primed, rule.basinElement());
            if (match.isEmpty()) continue;
            ItemStack out = basin.introduceElement(rule.basinElement());
            if (out.isEmpty()) continue;
            Identifier made = FulgurumItems.reactionId(out);
            if (made == null || out.getCount() != 1 || !spire.tryCapture(made)) drop(level, p.above(), out);
            return;
        }
    }
}
