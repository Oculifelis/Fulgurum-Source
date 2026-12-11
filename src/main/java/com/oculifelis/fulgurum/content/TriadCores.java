package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;

/**
 * Triad Core (week 26). Sits on a Warding Cairn that stands on a Basalt Pedestal and runs a second reaction rule with
 * the cairn's own. Filters come in through item tags, so Lararium, Perigee and Campanile need no compile link.
 */
public final class TriadCores {
    private TriadCores() {}

    private static final Rules R = Rules.TRIAD_CORE;
    public static final TagKey<Item> GUEST_FILTERS = TagKey.create(Registries.ITEM, Fulgurum.id("triad_guest_filters"));
    public static final TagKey<Item> NIGHT_FILTERS = TagKey.create(Registries.ITEM, Fulgurum.id("triad_night_filters"));
    public static final TagKey<Item> BELL_FILTERS = TagKey.create(Registries.ITEM, Fulgurum.id("triad_bell_filters"));

    public static final String NONE = "";
    public static final String GUEST = "guest";
    public static final String NIGHT = "night";
    public static final String BELL = "bell";

    public static void init() {
        NeoForge.EVENT_BUS.addListener(TriadCores::onGameEvent);
    }

    public static boolean requirePedestal() {
        return R.b("require_pedestal_base", true);
    }

    public static int radiusBonus() {
        return (int) Math.round(Math.max(0.0, R.d("radius_bonus_blocks", 2.0)));
    }

    public static int hardMax() {
        return (int) Math.round(Math.max(1.0, R.d("hard_max_radius_blocks", 16.0)));
    }

    public static boolean forbidDuplicates() {
        return R.b("forbid_duplicate_ward_rules", true);
    }

    public static boolean allowLenses() {
        return R.b("allow_cairn_lenses_with_triad", false);
    }

    public static int bellRange() {
        return Math.max(1, Math.min(16, R.i("bell_toggle_range_blocks", 8)));
    }

    public static int bellCooldown() {
        return Math.max(0, R.i("bell_toggle_cooldown_ticks", 20));
    }

    /** The filter kind an item gives, or {@link #NONE}. */
    public static String filterKind(ItemStack stack) {
        if (stack.isEmpty()) return NONE;
        if (stack.is(GUEST_FILTERS)) return GUEST;
        if (stack.is(NIGHT_FILTERS)) return NIGHT;
        if (stack.is(BELL_FILTERS)) return BELL;
        return NONE;
    }

    /** Whether a filled, harmonized core's second rule runs under filter {@code kind}. */
    public static boolean secondaryRuns(String kind, boolean bellOn, boolean night, boolean lunar) {
        if (BELL.equals(kind) && !bellOn) return false;
        return !NIGHT.equals(kind) || night || !lunar;
    }

    /** Players and their tame animals count as guests for a guest filter. */
    public static boolean isGuest(Entity e) {
        return e instanceof Player || (e instanceof TamableAnimal t && t.isTame());
    }

    private static void onGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        boolean note = event.getVanillaEvent().is(GameEvent.NOTE_BLOCK_PLAY);
        if (!note && !event.getVanillaEvent().is(GameEvent.BLOCK_CHANGE)) return;
        BlockPos pos = BlockPos.containing(event.getEventPosition());
        BlockState state = level.getBlockState(pos);
        if (state.is(ChimeResonators.RESONANT_BELLS) || state.is(Blocks.BELL)) bellRung(level, pos);
    }

    /** A bell rang at {@code bell}: every bell-filtered Triad Core in range flips its second rule. Returns how many flipped. */
    public static int bellRung(ServerLevel level, BlockPos bell) {
        int range = bellRange();
        int flipped = 0;
        for (BlockPos p : ChunkBlockIndex.TRIADS.findWithin(level, bell, range)) {
            if (p.distSqr(bell) > (double) range * range) continue;
            if (level.getBlockEntity(p) instanceof TriadCoreBlockEntity core && core.bellToggle()) flipped++;
        }
        return flipped;
    }
}
