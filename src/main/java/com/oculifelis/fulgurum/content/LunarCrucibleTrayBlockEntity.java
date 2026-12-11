package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/**
 * Lunar Crucible Tray (week 14). Holds one Reaction Shard or Core and a steeping medium. Water with an amethyst shard
 * steeps under an open night sky into the {@code fulgurum:night} phase; a Perigee brine steeps anywhere, day or night,
 * into that brine's phase. The finished shard keeps its reaction and grade; steeping again replaces the older phase.
 */
public class LunarCrucibleTrayBlockEntity extends DeviceBlockEntity implements JadeInfo {
    public static final Identifier WATER = com.oculifelis.fulgurum.Fulgurum.id("water");
    private ItemStack shard = ItemStack.EMPTY;
    private Identifier medium;
    private boolean catalyst;
    private int progress;

    public LunarCrucibleTrayBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.LUNAR_CRUCIBLE_TRAY_BE.get(), pos, state);
    }

    public ItemStack shard() {
        return shard;
    }

    public Identifier medium() {
        return medium;
    }

    public int progress() {
        return progress;
    }

    public boolean solo() {
        return WATER.equals(medium);
    }

    public int needed() {
        return solo() ? PhaseSteeping.soloTicks() : PhaseSteeping.brineTicks();
    }

    public boolean insert(ItemStack stack) {
        if (!shard.isEmpty() || !PhaseSteeping.steepable(stack)) return false;
        shard = stack.copyWithCount(1);
        progress = 0;
        sync();
        return true;
    }

    /** Pours a medium in: {@link #WATER} or a brine item id. False when the tray already holds one. */
    public boolean fill(Identifier what) {
        if (medium != null || what == null) return false;
        medium = what;
        catalyst = false;
        progress = 0;
        sync();
        return true;
    }

    public boolean addCatalyst() {
        if (!solo() || catalyst) return false;
        catalyst = true;
        sync();
        return true;
    }

    public void clearMedium() {
        medium = null;
        catalyst = false;
        progress = 0;
        sync();
    }

    public ItemStack takeShard() {
        ItemStack out = shard;
        shard = ItemStack.EMPTY;
        progress = 0;
        sync();
        return out;
    }

    /** True when the tray can steep this tick: night dew needs the amethyst, an open sky and night; brine needs nothing. */
    public boolean canSteep(boolean night, boolean openSky) {
        if (shard.isEmpty() || medium == null) return false;
        if (!solo()) return true;
        return catalyst && night && openSky;
    }

    /** Advances one tick; returns true on the tick the shard finishes. Public so tests can pass the sky in. */
    public boolean advance(boolean night, boolean openSky) {
        if (!canSteep(night, openSky)) return false;
        progress++;
        if (progress < needed()) {
            setChanged();
            return false;
        }
        shard = PhaseSteeping.tune(shard, solo() ? PhaseSteeping.NIGHT : medium);
        medium = null;
        catalyst = false;
        progress = 0;
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 0.3,
                worldPosition.getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.01);
        }
        sync();
        return true;
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (level == null || shard.isEmpty() || medium == null) return;
        boolean night = PhaseSteeping.nightHere(level);
        boolean sky = level.canSeeSky(worldPosition.above());
        advance(night, sky);
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        boolean free = player.getAbilities().instabuild;
        if (PhaseSteeping.steepable(stack)) {
            if (!shard.isEmpty()) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (insert(stack) && !free) stack.shrink(1);
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (fill(WATER)) {
                if (!free) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.tray_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.AMETHYST_SHARD)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (addCatalyst()) {
                if (!free) stack.shrink(1);
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.tray_needs_water"));
            }
            return InteractionResult.SUCCESS;
        }
        Identifier brine = PhaseSteeping.brineOf(stack);
        if (brine != null) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (fill(brine)) {
                if (!free) {
                    ItemStack left = PhaseSteeping.emptied(stack);
                    stack.shrink(1);
                    if (!left.isEmpty()) {
                        if (stack.isEmpty()) player.setItemInHand(hand, left);
                        else give(player, left);
                    }
                }
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.tray_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (medium == null) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            clearMedium();
            return InteractionResult.SUCCESS;
        }
        if (shard.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        give(player, takeShard());
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        if (shard.isEmpty()) return 0;
        if (medium == null) return PhaseSteeping.phase(shard) != null ? 15 : 1;
        return 1 + Math.round(13.0F * progress / needed());
    }

    @Override
    public void dropContents() {
        if (!shard.isEmpty()) drop(takeShard());
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (shard.isEmpty()) {
            out.accept(Component.translatable("jade.fulgurum.tray_empty").withStyle(ChatFormatting.GRAY));
        } else {
            out.accept(Component.translatable("jade.fulgurum.tray_shard", shard.getHoverName()));
        }
        if (medium == null) {
            out.accept(Component.translatable("jade.fulgurum.tray_no_medium").withStyle(ChatFormatting.GRAY));
            return;
        }
        Component name = solo() ? Component.translatable(catalyst ? "jade.fulgurum.tray_dew" : "jade.fulgurum.tray_water")
            : PhaseSteeping.phaseName(medium);
        out.accept(Component.translatable("jade.fulgurum.tray_medium", name).withStyle(ChatFormatting.DARK_AQUA));
        if (!shard.isEmpty()) {
            out.accept(Component.translatable("jade.fulgurum.tray_progress", Math.round(100.0F * progress / needed()))
                .withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!shard.isEmpty()) out.store("shard", ItemStack.CODEC, shard);
        if (medium != null) out.putString("medium", medium.toString());
        out.putBoolean("catalyst", catalyst);
        out.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        shard = in.read("shard", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        String m = in.getStringOr("medium", "");
        medium = m.isEmpty() ? null : Identifier.tryParse(m);
        catalyst = in.getBooleanOr("catalyst", false);
        progress = in.getIntOr("progress", 0);
    }
}
