package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Lightning Catcher (week 23): keeps the time of its last shard so it can cool down between bolts. */
public class LightningCatcherBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private static final long NEVER = Long.MIN_VALUE / 2;
    private long lastShard = NEVER;
    @Nullable private Identifier lastReaction;

    public LightningCatcherBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.LIGHTNING_CATCHER_BE.get(), pos, state);
    }

    @Override
    protected ChunkBlockIndex index() {
        return ChunkBlockIndex.CATCHERS;
    }

    private long now() {
        return level == null ? 0L : level.getGameTime();
    }

    public int cooldownLeft() {
        long left = lastShard + LightningCatchers.cooldown() - now();
        return left > 0 ? (int) left : 0;
    }

    @Nullable public Identifier lastReaction() {
        return lastReaction;
    }

    /** Starts the cooldown and returns true, or false while the catcher is still cooling. */
    boolean tryStartCooldown() {
        if (cooldownLeft() > 0) return false;
        lastShard = now();
        setChanged();
        return true;
    }

    void caught(@Nullable Identifier reaction) {
        lastReaction = reaction;
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                worldPosition.getZ() + 0.5, 12, 0.2, 0.3, 0.2, 0.05);
            sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 0.7F);
        }
        sync();
    }

    @Override
    public int comparator() {
        return cooldownLeft() > 0 ? 15 : 0;
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (level == null) return;
        out.accept(Component.translatable("jade.fulgurum.catcher_tower", LightningCatchers.towerHeight(level, worldPosition),
            LightningCatchers.minConduits()));
        out.accept(Component.translatable(LightningCatchers.openSky(level, worldPosition)
            ? "jade.fulgurum.catcher_sky" : "jade.fulgurum.catcher_no_sky"));
        int left = cooldownLeft();
        out.accept(left > 0
            ? Component.translatable("jade.fulgurum.catcher_cooling", (left + 19) / 20)
            : Component.translatable("jade.fulgurum.catcher_ready"));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("last_shard", lastShard);
        if (lastReaction != null) out.putString("last_reaction", lastReaction.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lastShard = in.getLongOr("last_shard", NEVER);
        lastReaction = in.getString("last_reaction").map(Identifier::tryParse).orElse(null);
    }
}
