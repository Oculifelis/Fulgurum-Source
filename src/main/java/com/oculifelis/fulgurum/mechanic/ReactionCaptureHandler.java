package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.element.ElementEvents;
import com.fundamentum.port.FId;
import com.fundamentum.unlock.Unlocks;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.ResonanceRule;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

public final class ReactionCaptureHandler {
    private ReactionCaptureHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ReactionCaptureHandler::onElementReacted);
    }

    private static void onElementReacted(ElementEvents.Reacted event) {
        LivingEntity target = event.getTarget();
        Level level = target.level();
        if (level.isClientSide()) return;

        Identifier reactionId = event.getId();
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        double chance = entry != null ? entry.captureChance() : 1.0;
        chance += FulgurumTables.moonBonus(level).map(m -> m.captureChanceBonus()).orElse(0.0);

        // Resonance: a mob carrying a rule's effect (Campanile's Discord by default) is easier to catch and gives more.
        int shards = 1;
        for (ResonanceRule rule : FulgurumTables.resonancesOn(target)) {
            chance += rule.captureChanceBonus();
            shards += rule.bonusShards();
        }

        Entity attacker = event.getSource() != null ? event.getSource().getEntity() : null;
        if (attacker instanceof ServerPlayer sp) {
            Unlocks.grant(sp, FId.of(Fulgurum.MODID, "reaction/" + reactionId.getPath()));
        }

        if (chance < 1.0 && level.getRandom().nextDouble() > chance) {
            return;
        }

        // First try nearby loaded Catcher Spires, stretched by Spire Conduits and joined by Brass Link Caps
        if (com.oculifelis.fulgurum.content.SpireExtenders.capture(level, target.blockPosition(), reactionId, shards) != null) return;

        // Otherwise check if the triggering player holds a Fulgurite Rod
        if (attacker instanceof ServerPlayer sp) {
            ItemStack rod = sp.getMainHandItem().is(FulgurumItems.FULGURITE_ROD.get()) ? sp.getMainHandItem()
                : sp.getOffhandItem().is(FulgurumItems.FULGURITE_ROD.get()) ? sp.getOffhandItem() : ItemStack.EMPTY;
            if (!rod.isEmpty()) {
                // A rod tuned by an Arc Fork to one of this reaction's elements leans the roll toward Pure
                double extraPure = com.oculifelis.fulgurum.content.RodTuning.onCatch(sp, rod, reactionId, target);
                ItemStack shard = com.oculifelis.fulgurum.api.ShardGradeHelper.setGrade(FulgurumItems.createShard(reactionId, shards),
                    com.oculifelis.fulgurum.api.ShardGradeHelper.roll(level.getRandom(),
                        com.oculifelis.fulgurum.api.ShardGradeHelper.ROD_CATCH, level.isThundering(), extraPure));
                com.oculifelis.fulgurum.content.AssayersKits.absorb(sp, shard);
                if (!shard.isEmpty() && !sp.getInventory().add(shard)) {
                    sp.drop(shard, false);
                }
                level.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.5F);
            }
        }
    }
}
