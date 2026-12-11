package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Signal Prism (week 19). Unfiltered, it latches the last reaction heard near it and holds that reaction's signal
 * strength on a comparator. With a Reaction Shard set as a filter, it gives a full-strength pulse only when that
 * reaction fires. A blank Specimen Slip used on it is stamped with the reaction it last heard.
 */
public class SignalPrismBlockEntity extends DeviceBlockEntity implements JadeInfo {
    @Nullable private Identifier latched;
    @Nullable private Identifier filter;
    @Nullable private Identifier lastSeen;
    private long pulseUntil = Long.MIN_VALUE / 2;

    public SignalPrismBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.SIGNAL_PRISM_BE.get(), pos, state);
    }

    @Nullable public Identifier latched() { return latched; }
    @Nullable public Identifier filter() { return filter; }
    @Nullable public Identifier lastSeen() { return lastSeen; }

    public void setFilter(@Nullable Identifier id) {
        filter = id;
        latched = null;
        pulseUntil = Long.MIN_VALUE / 2;
        sync();
    }

    public void clear() {
        latched = null;
        filter = null;
        pulseUntil = Long.MIN_VALUE / 2;
        sync();
    }

    private long now() {
        return level == null ? 0L : level.getGameTime();
    }

    public boolean pulsing() {
        return now() < pulseUntil;
    }

    /** A reaction fired within the listen radius. */
    public void heard(Identifier reaction) {
        lastSeen = reaction;
        if (filter != null) {
            if (!filter.equals(reaction)) {
                setChanged();
                return;
            }
            pulseUntil = now() + SignalPrisms.pulseTicks();
        } else {
            latched = reaction;
        }
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9,
                worldPosition.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.0);
        }
        sync();
    }

    @Override
    protected ChunkBlockIndex index() {
        return ChunkBlockIndex.PRISMS;
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (filter != null && pulseUntil != Long.MIN_VALUE / 2 && !pulsing()) {
            pulseUntil = Long.MIN_VALUE / 2;
            sync();
        }
    }

    @Override
    public int comparator() {
        if (filter != null) return pulsing() ? 15 : 0;
        return latched == null ? 0 : SignalPrisms.signal(latched);
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (stack.is(FulgurumItems.REACTION_SHARD.get())) {
            Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
            if (id == null) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                setFilter(id);
                player.sendOverlayMessage(Component.translatable("message.fulgurum.prism_filter", SpecimenSlips.name(id)));
                level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(FulgurumContent.SPECIMEN_SLIP.get()) && SpecimenSlips.record(stack) == null) {
            Identifier heard = latched != null ? latched : lastSeen;
            if (heard == null) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.fulgurum.prism_nothing"));
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                ItemStack slip = SpecimenSlips.stamp(stack, List.of(heard), player.getGameProfile().name());
                if (!player.getAbilities().instabuild) stack.shrink(1);
                give(player, slip);
                level.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.isEmpty() && player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                clear();
                player.sendOverlayMessage(Component.translatable("message.fulgurum.prism_cleared"));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (filter != null) {
            out.accept(Component.translatable("jade.fulgurum.prism_filter", SpecimenSlips.name(filter)));
        } else {
            out.accept(Component.translatable("jade.fulgurum.prism_memory"));
        }
        if (lastSeen != null) out.accept(Component.translatable("jade.fulgurum.prism_last", SpecimenSlips.name(lastSeen)));
        out.accept(Component.translatable("jade.fulgurum.prism_output", Math.max(0, comparator())));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (latched != null) out.putString("latched", latched.toString());
        if (filter != null) out.putString("filter", filter.toString());
        if (lastSeen != null) out.putString("last_seen", lastSeen.toString());
        out.putLong("pulse_until", pulseUntil);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        latched = parse(in.getStringOr("latched", ""));
        filter = parse(in.getStringOr("filter", ""));
        lastSeen = parse(in.getStringOr("last_seen", ""));
        pulseUntil = in.getLongOr("pulse_until", Long.MIN_VALUE / 2);
    }

    @Nullable
    private static Identifier parse(String s) {
        return s == null || s.isEmpty() ? null : Identifier.tryParse(s);
    }
}
