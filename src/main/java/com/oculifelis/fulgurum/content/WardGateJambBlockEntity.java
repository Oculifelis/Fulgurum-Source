package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Ward Gate Jamb (week 11). Two jambs facing each other across an open gap of 1 to {@code max_span_blocks} link into
 * a gate. One of them holds a Tempered Core; every 5 ticks that jamb strips matching auras off hostile creatures in the
 * doorway, one charge per creature, with a per-creature debounce. Players are left alone unless they sneak through
 * holding an Assaying Glass. An empty hand takes the core back out with its charges kept on it.
 */
public class WardGateJambBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private static final int SCAN_INTERVAL = 5;
    private ItemStack core = ItemStack.EMPTY;
    private int charges;
    private final double[] chargeCarry = {0.0};
    private int clock;
    private final Map<UUID, Long> lastStrip = new HashMap<>();

    public WardGateJambBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.WARD_GATE_JAMB_BE.get(), pos, state);
    }

    public ItemStack core() {
        return core;
    }

    public boolean hasCore() {
        return !core.isEmpty();
    }

    public int charges() {
        return charges;
    }

    public int maxCharges() {
        return hasCore() ? WardGates.maxCharges(core) : 0;
    }

    /** Puts one core in; refuses when this jamb or its partner already holds one. */
    public boolean install(ItemStack stack) {
        if (hasCore() || !stack.is(FulgurumItems.TEMPERED_CORE.get())) return false;
        WardGateJambBlockEntity partner = partner();
        if (partner != null && partner.hasCore()) return false;
        ItemStack one = stack.copyWithCount(1);
        charges = WardGates.charges(one);
        if (charges <= 0) return false;
        one.remove(FulgurumComponents.GATE_CHARGES.get());
        core = one;
        sync();
        return true;
    }

    /** The core as an item, carrying its remaining charges. */
    private ItemStack takeCore() {
        ItemStack out = core.copy();
        if (charges < WardGates.maxCharges(out)) out.set(FulgurumComponents.GATE_CHARGES.get(), charges);
        core = ItemStack.EMPTY;
        charges = 0;
        lastStrip.clear();
        sync();
        return out;
    }

    /** The linked partner jamb across an open gap, or null when unpaired or its chunk is not loaded. */
    public @Nullable WardGateJambBlockEntity partner() {
        Direction dir = partnerDirection();
        if (dir == null || level == null) return null;
        for (int i = 2; i <= WardGates.maxSpan() + 1; i++) {
            BlockPos p = worldPosition.relative(dir, i);
            if (level.getBlockEntity(p) instanceof WardGateJambBlockEntity other) return other;
        }
        return null;
    }

    /** Gap width in blocks to the partner, or 0. */
    public int span() {
        WardGateJambBlockEntity other = partner();
        if (other == null) return 0;
        return (int) Math.round(Math.sqrt(worldPosition.distSqr(other.worldPosition))) - 1;
    }

    @Nullable
    private Direction partnerDirection() {
        if (level == null) return null;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int i = 1; i <= WardGates.maxSpan() + 1; i++) {
                BlockPos p = worldPosition.relative(dir, i);
                if (!level.isLoaded(p)) break;
                if (i >= 2 && level.getBlockEntity(p) instanceof WardGateJambBlockEntity) return dir;
                if (!open(level, p) || !open(level, p.above())) break;
            }
        }
        return null;
    }

    /** A doorway block counts as open when nothing solid fills it: air, plants, an open or closed door or gate. */
    private static boolean open(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(BlockTags.DOORS) || s.is(BlockTags.FENCE_GATES) || s.is(BlockTags.TRAPDOORS)) return true;
        return s.getCollisionShape(level, pos).isEmpty();
    }

    /** The doorway the pair guards, from just past this jamb to just before the partner, gate_height_blocks tall. */
    public @Nullable AABB doorway() {
        WardGateJambBlockEntity other = partner();
        if (other == null) return null;
        Direction dir = partnerDirection();
        BlockPos a = worldPosition.relative(dir);
        BlockPos b = other.worldPosition.relative(dir.getOpposite());
        int h = WardGates.gateHeight();
        return new AABB(Math.min(a.getX(), b.getX()), worldPosition.getY(), Math.min(a.getZ(), b.getZ()),
            Math.max(a.getX(), b.getX()) + 1, worldPosition.getY() + h, Math.max(a.getZ(), b.getZ()) + 1);
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (!hasCore() || !(level instanceof ServerLevel server)) return;
        if (++clock % SCAN_INTERVAL != 0) return;
        scan(server);
    }

    /** One doorway pass: strips each hostile creature (and any sneaking assayer) once per debounce window. */
    public int scan(ServerLevel server) {
        AABB box = doorway();
        if (box == null || !hasCore()) return 0;
        long now = server.getGameTime();
        int debounce = WardGates.debounceTicks();
        lastStrip.values().removeIf(t -> now - t > debounce + 100);
        int stripped = 0;
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (!hasCore()) break;
            if (tryStrip(server, e, now, debounce)) stripped++;
        }
        if (stripped > 0) sync();
        return stripped;
    }

    /** Scans one entity that may not be tracked by the level's entity lookup (such as a fake player). */
    public boolean scanOne(ServerLevel server, LivingEntity e) {
        AABB box = doorway();
        if (box == null || !hasCore() || !e.isAlive() || !box.intersects(e.getBoundingBox())) return false;
        boolean hit = tryStrip(server, e, server.getGameTime(), WardGates.debounceTicks());
        if (hit) sync();
        return hit;
    }

    private boolean tryStrip(ServerLevel server, LivingEntity e, long now, int debounce) {
        if (!(e instanceof Enemy) && !(e instanceof Player p && assays(p))) return false;
        Long last = lastStrip.get(e.getUUID());
        if (last != null && now - last < debounce) return false;
        if (!WardGates.strip(core, e)) return false;
        lastStrip.put(e.getUUID(), now);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(),
            12, 0.3, 0.4, 0.3, 0.05);
        // Week 24: a Basalt Pedestal under either jamb means some strips cost no charge.
        WardGateJambBlockEntity other = partner();
        boolean underOther = other != null && CoreStabilizers.pedestalUnder(server, other.worldPosition) != null
            && CoreStabilizers.pedestalUnder(server, worldPosition) == null;
        int cost = CoreStabilizers.due(server, underOther ? other.worldPosition : worldPosition, chargeCarry);
        charges -= cost;
        if (cost > 0 && charges <= 0) {
            core = ItemStack.EMPTY;
            charges = 0;
            server.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                worldPosition.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.01);
        }
        return true;
    }

    private static boolean assays(Player player) {
        return player.isShiftKeyDown() && (player.getMainHandItem().is(FulgurumItems.ASSAYING_GLASS.get())
            || player.getOffhandItem().is(FulgurumItems.ASSAYING_GLASS.get()));
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (stack.is(FulgurumItems.TEMPERED_CORE.get())) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (install(stack)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
            } else {
                player.sendOverlayMessage(Component.translatable(hasCore() ? "message.fulgurum.ward_gate_full"
                    : "message.fulgurum.ward_gate_partner_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty() || !hasCore()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        give(player, takeCore());
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        int max = maxCharges();
        return max <= 0 ? 0 : Math.max(1, Math.round(15.0F * charges / max));
    }

    @Override
    public void dropContents() {
        if (hasCore()) drop(takeCore());
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        int span = span();
        out.accept(span > 0 ? Component.translatable("jade.fulgurum.ward_gate_linked", span)
            : Component.translatable("jade.fulgurum.ward_gate_unpaired").withStyle(ChatFormatting.GRAY));
        WardGateJambBlockEntity holder = hasCore() ? this : partner();
        if (holder == null || !holder.hasCore()) {
            out.accept(Component.translatable("jade.fulgurum.ward_gate_no_core").withStyle(ChatFormatting.GRAY));
            return;
        }
        out.accept(Component.translatable(WardGates.isEndCore(holder.core) ? "jade.fulgurum.ward_gate_end_core"
            : "jade.fulgurum.ward_gate_core").withStyle(ChatFormatting.AQUA));
        out.accept(Component.translatable("jade.fulgurum.ward_gate_charges", holder.charges, holder.maxCharges()));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!core.isEmpty()) out.store("core", ItemStack.CODEC, core);
        out.putInt("charges", charges);
        out.putInt("clock", clock);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        core = in.read("core", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        charges = in.getIntOr("charges", 0);
        clock = in.getIntOr("clock", 0);
    }
}
