package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.JadeInfo;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A Crystal Striker Plate: remembers when it last resonated so a fast bell clock cannot spam its basins. */
public class CrystalStrikerPlateBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private static final long NEVER = Long.MIN_VALUE / 2;
    private long lastResonance = NEVER;

    public CrystalStrikerPlateBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.CRYSTAL_STRIKER_PLATE_BE.get(), pos, state);
    }

    /** The Reaction Basins beside the plate, in north-east-south-west order, capped at max_adjacent_basins. */
    public List<ReactionBasinBlockEntity> basins() {
        List<ReactionBasinBlockEntity> out = new ArrayList<>();
        if (level == null) return out;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (out.size() >= ChimeResonators.maxBasins()) break;
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof ReactionBasinBlockEntity basin) out.add(basin);
        }
        return out;
    }

    public int cooldownLeft() {
        if (level == null) return 0;
        return (int) Math.max(0, lastResonance + ChimeResonators.cooldown() - level.getGameTime());
    }

    /** Feeds each basin beside the plate and returns how many took progress. Nothing happens while cooling down. */
    public int resonate(double gain) {
        if (!(level instanceof ServerLevel sl) || cooldownLeft() > 0) return 0;
        long now = sl.getGameTime();
        int fed = 0;
        for (ReactionBasinBlockEntity basin : basins()) {
            if (basin.catalyze(gain, now, ChimeResonators.basinCooldown())) fed++;
        }
        lastResonance = now;
        setChanged();
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 0.3,
            worldPosition.getZ() + 0.5, 6 + 4 * fed, 0.35, 0.05, 0.35, 0.05);
        if (fed > 0) {
            sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        return fed;
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        out.accept(Component.translatable("jade.fulgurum.striker_basins", basins().size(), ChimeResonators.maxBasins()));
        int left = cooldownLeft();
        out.accept(left > 0
            ? Component.translatable("jade.fulgurum.striker_cooldown", (left + 19) / 20)
            : Component.translatable("jade.fulgurum.striker_ready"));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("last_resonance", lastResonance);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lastResonance = in.getLongOr("last_resonance", NEVER);
    }
}
