package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Breather Siphon (week 16). Sits on a Catcher Spire or the top Spire Conduit over one. Each reaction that spire catches
 * gives breaths to a Lararium Hollow Heart within {@code room_search_radius} (more for a Pure shard), at most once per
 * {@code siphon_cooldown_ticks} per siphon and once per {@code heart_feed_cooldown_ticks} per heart. With no heart near,
 * each catch stores a static charge instead, read by a comparator and cleared by a redstone pulse.
 */
public class BreatherSiphonBlockEntity extends DeviceBlockEntity implements JadeInfo {
    /** Last feed time per heart, shared by every siphon so a ring of spires can't feed one room faster. */
    private static final Map<String, Long> HEART_FED = new HashMap<>();
    private int charges;
    private long lastFeed = Long.MIN_VALUE / 2;
    private boolean powered;

    public BreatherSiphonBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.BREATHER_SIPHON_BE.get(), pos, state);
    }

    public static int breathsStandard() {
        return Math.max(0, Rules.BREATHER_SIPHON.i("breaths_per_catch_standard", 1));
    }

    public static int breathsPure() {
        return Math.max(0, Rules.BREATHER_SIPHON.i("breaths_per_catch_pure", 2));
    }

    public static int cooldown() {
        return Math.max(0, Rules.BREATHER_SIPHON.i("siphon_cooldown_ticks", 100));
    }

    public static int heartCooldown() {
        return Math.max(0, Rules.BREATHER_SIPHON.i("heart_feed_cooldown_ticks", 60));
    }

    public static int searchRadius() {
        return Math.max(1, Math.min(8, Rules.BREATHER_SIPHON.i("room_search_radius", 4)));
    }

    public static int maxCharges() {
        return Math.max(1, Rules.BREATHER_SIPHON.i("max_stored_comparator_charges", 4));
    }

    /** Called after a spire stores a catch: the siphon on top of its column, if any, takes the catch. */
    public static void onCatch(Level level, BlockPos spirePos, int pureShards) {
        BlockPos top = spirePos.above(SpireExtenders.conduitsUp(level, spirePos) + 1);
        if (level.isLoaded(top) && level.getBlockEntity(top) instanceof BreatherSiphonBlockEntity siphon) {
            siphon.caught(pureShards > 0);
        }
    }

    /** The spire this siphon caps, or null when it sits on anything else. */
    public BlockPos spire() {
        return level == null ? null : SpireExtenders.spireBelow(level, worldPosition);
    }

    public BlockEntity heart() {
        if (level == null) return null;
        return LarariumLink.nearestHeart(level, worldPosition, searchRadius());
    }

    public int charges() {
        return charges;
    }

    public int cooldownLeft() {
        if (level == null) return 0;
        return (int) Math.max(0, lastFeed + cooldown() - level.getGameTime());
    }

    private static String key(Level level, BlockPos pos) {
        ResourceKey<Level> dim = level.dimension();
        return dim.identifier() + "@" + pos.asLong();
    }

    /** One caught reaction. Returns the breaths given to a heart (0 when it stored a charge or was on cooldown). */
    public int caught(boolean pure) {
        if (level == null || level.isClientSide() || spire() == null) return 0;
        BlockEntity h = heart();
        if (h == null) {
            if (charges < maxCharges()) {
                charges++;
                sync();
            }
            return 0;
        }
        long now = level.getGameTime();
        if (now - lastFeed < cooldown()) return 0;
        String k = key(level, h.getBlockPos());
        Long fed = HEART_FED.get(k);
        if (fed != null && now - fed < heartCooldown() && now >= fed) return 0;
        int given = LarariumLink.addBreaths(h, pure ? breathsPure() : breathsStandard());
        lastFeed = now;
        HEART_FED.put(k, now);
        if (given > 0 && level instanceof ServerLevel sl) {
            BlockPos hp = h.getBlockPos();
            sl.sendParticles(ParticleTypes.END_ROD, hp.getX() + 0.5, hp.getY() + 1.0, hp.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.01);
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        sync();
        return given;
    }

    /** A rising redstone edge clears the stored charges. */
    public void redstone(boolean on) {
        if (on && !powered && charges > 0) {
            charges = 0;
            sync();
        }
        powered = on;
    }

    @Override
    public int comparator() {
        return (int) Math.floor(15.0 * charges / maxCharges());
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        out.accept(Component.translatable(spire() != null ? "jade.fulgurum.siphon_mounted" : "jade.fulgurum.siphon_unmounted")
            .withStyle(spire() != null ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        BlockEntity h = heart();
        if (h != null) {
            String n = LarariumLink.name(h);
            out.accept(Component.translatable("jade.fulgurum.siphon_room", n.isEmpty() ? Component.translatable("jade.fulgurum.siphon_hollow") : Component.literal(n),
                LarariumLink.breaths(h), LarariumLink.maxBreaths(h)));
            int left = cooldownLeft();
            out.accept(left > 0 ? Component.translatable("jade.fulgurum.siphon_cooldown", (left + 19) / 20)
                : Component.translatable("jade.fulgurum.siphon_ready"));
        } else {
            out.accept(Component.translatable("jade.fulgurum.siphon_no_room").withStyle(ChatFormatting.GRAY));
            out.accept(Component.translatable("jade.fulgurum.siphon_charges", charges, maxCharges()));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putInt("charges", charges);
        o.putLong("last_feed", lastFeed);
        o.putBoolean("powered", powered);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        charges = in.getIntOr("charges", 0);
        lastFeed = in.getLongOr("last_feed", Long.MIN_VALUE / 2);
        powered = in.getBooleanOr("powered", false);
    }
}
