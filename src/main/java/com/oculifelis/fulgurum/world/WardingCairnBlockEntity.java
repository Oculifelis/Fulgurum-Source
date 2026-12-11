package com.oculifelis.fulgurum.world;

import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumBlockEntities;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class WardingCairnBlockEntity extends BlockEntity implements JadeInfo {
    public static final int MAX_QUERY_RADIUS = 32;

    private Identifier reactionId;
    private boolean tempered;
    private String grade = com.oculifelis.fulgurum.api.ShardGradeHelper.FLAWED;
    /** Radius added by nearby Reaction Pedestals; -1 until worked out again. Not saved. */
    private int pedestalBonus = -1;
    /** Mounted Cairn Lens item (week 06) and the face it sits on; null when bare. */
    private Identifier lensItem;
    private net.minecraft.core.Direction lensFace = net.minecraft.core.Direction.UP;
    /** Phase the socketed crystal was steeped in (week 14), or null. */
    private Identifier phase;
    public static final int PEDESTAL_REACH = 2;
    public static final int PEDESTAL_STEP = 2;
    public static final int PEDESTAL_CAP = 4;

    public WardingCairnBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumBlockEntities.WARDING_CAIRN.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ChunkBlockIndex.CAIRNS.add(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        ChunkBlockIndex.CAIRNS.remove(level, worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        ChunkBlockIndex.CAIRNS.remove(level, worldPosition);
        super.onChunkUnloaded();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !level.isClientSide()) {
            ItemStack crystal = removeCrystal();
            if (!crystal.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, crystal);
            }
            ItemStack lens = removeLens();
            if (!lens.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, lens);
            }
            ChunkBlockIndex.CAIRNS.remove(level, pos);
        }
        super.preRemoveSideEffects(pos, state);
    }

    public Identifier reactionId() {
        return reactionId;
    }

    public boolean tempered() {
        return tempered;
    }

    @Override
    public void jadeLines(java.util.function.Consumer<net.minecraft.network.chat.Component> out) {
        com.oculifelis.fulgurum.content.CairnLenses.Lens lens = lens();
        if (lens != null && lens.corridor()) {
            int len = corridorLength();
            int w = (int) Math.round(lens.halfWidth() * 2);
            out.accept(net.minecraft.network.chat.Component.translatable("jade.fulgurum.lens_corridor",
                lensFace.getSerializedName(), len, w, w));
        } else if (lens != null) {
            out.accept(net.minecraft.network.chat.Component.translatable("jade.fulgurum.lens_focus",
                effectiveRadius(), lens.potencyBonus()));
        }
        if (reactionId == null) return;
        out.accept(net.minecraft.network.chat.Component.translatable("jade.fulgurum.grade",
            net.minecraft.network.chat.Component.translatable("grade.fulgurum." + grade),
            com.oculifelis.fulgurum.api.ShardGradeHelper.purity(grade)).withStyle(net.minecraft.ChatFormatting.GRAY));
        if (phase != null) {
            boolean night = com.oculifelis.fulgurum.content.PhaseSteeping.nightHere(level);
            out.accept(net.minecraft.network.chat.Component.translatable(night ? "jade.fulgurum.phase_active" : "jade.fulgurum.phase_daytime",
                com.oculifelis.fulgurum.content.PhaseSteeping.phaseName(phase), phaseBonus(true))
                .withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
        }
    }

    /** Waxing trait: every second, loose items and experience in the field drift toward the cairn. */
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, WardingCairnBlockEntity be) {
        if (be.phase == null || level.getGameTime() % 20 != 0) return;
        if (!com.oculifelis.fulgurum.content.PhaseSteeping.flag(be.phase, "gentle_item_pull")) return;
        double strength = com.oculifelis.fulgurum.data.Rules.PHASE_STEEPING.d("pull_strength", 0.08);
        int r = be.effectiveRadius();
        net.minecraft.world.phys.Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(pos);
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(pos).inflate(r);
        for (net.minecraft.world.entity.Entity e : level.getEntities((net.minecraft.world.entity.Entity) null, box,
            e -> e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb)) {
            net.minecraft.world.phys.Vec3 d = c.subtract(e.position());
            if (d.lengthSqr() < 1.5 || d.lengthSqr() > (double) r * r) continue;
            e.setDeltaMovement(e.getDeltaMovement().add(d.normalize().scale(strength)));
            e.hurtMarked = true;
        }
    }

    /** New Moon trait: the cairn's particle outlines stay hidden. */
    public boolean hidesParticles() {
        return phase != null && com.oculifelis.fulgurum.content.PhaseSteeping.flag(phase, "hide_cairn_particles");
    }

    /** Purity grade of the socketed crystal; flawed when none was set. */
    public String grade() {
        return grade;
    }

    /** The grade's cairn multiplier from the shard grade table (clouded 0.75, flawed 1.0, pure 1.5 by default). */
    public double gradeMultiplier() {
        return com.oculifelis.fulgurum.api.ShardGradeHelper.cairnMultiplier(grade);
    }

    public int effectiveRadius() {
        return effectiveRadius(com.oculifelis.fulgurum.content.PhaseSteeping.nightHere(level));
    }

    public Identifier phase() {
        return phase;
    }

    /** Sets the socketed crystal's steeped phase; cleared again when the crystal comes out. */
    public void setPhase(Identifier phase) {
        this.phase = reactionId == null ? null : phase;
        sync();
    }

    /** Extra radius from a phase-tuned crystal: the night bonus after dusk, any day share by day, none off the Overworld sky. */
    public int phaseBonus(boolean night) {
        if (phase == null || reactionId == null) return 0;
        if (level != null && !com.oculifelis.fulgurum.content.PhaseSteeping.lunar(level)) return 0;
        return com.oculifelis.fulgurum.content.PhaseSteeping.radiusBonus(phase, night);
    }

    /** Radius with the phase bonus worked out for night or day, so tests need no clock. */
    public int effectiveRadius(boolean night) {
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        int base = entry != null ? entry.cairn().radius() : 8;
        int scaled = (int) Math.round((tempered ? base * 2 : base) * gradeMultiplier());
        int radius = scaled + pedestalBonus() + phaseBonus(night);
        com.oculifelis.fulgurum.content.CairnLenses.Lens lens = lens();
        if (lens != null) radius = (int) Math.round(radius * lens.radiusMultiplier());
        if (triad() != null) {
            int max = com.oculifelis.fulgurum.content.TriadCores.hardMax();
            // The bonus stops at the hard cap; a field already wider than the cap keeps its size.
            radius = Math.max(radius, Math.min(radius + com.oculifelis.fulgurum.content.TriadCores.radiusBonus(), max));
        }
        return Math.min(MAX_QUERY_RADIUS, radius);
    }

    /** The harmonized Triad Core on top (week 26), or null. */
    public com.oculifelis.fulgurum.content.TriadCoreBlockEntity triad() {
        if (level == null || reactionId == null) return null;
        return level.getBlockEntity(worldPosition.above()) instanceof com.oculifelis.fulgurum.content.TriadCoreBlockEntity t
            && t.harmonized() ? t : null;
    }

    /** True when this cairn runs {@code id}: its own crystal, or the active second rule of a Triad Core on top. */
    public boolean hasRule(Identifier id) {
        if (id == null) return false;
        if (id.equals(reactionId)) return true;
        com.oculifelis.fulgurum.content.TriadCoreBlockEntity t = triad();
        return t != null && id.equals(t.secondary()) && t.secondaryActive();
    }

    /** True when a Triad Core guest filter leaves this entity out of the field. */
    public boolean exempts(net.minecraft.world.entity.Entity e) {
        com.oculifelis.fulgurum.content.TriadCoreBlockEntity t = triad();
        return t != null && t.exempts(e);
    }

    /** Damage multiplier for {@code id}: the Triad Core's second rule when it is that one, else this cairn's own. */
    public double effectiveDamageMultiplier(Identifier id) {
        if (id != null && !id.equals(reactionId)) {
            com.oculifelis.fulgurum.content.TriadCoreBlockEntity t = triad();
            if (t != null && id.equals(t.secondary())) return t.secondaryDamageMultiplier();
        }
        return effectiveDamageMultiplier();
    }

    /** The mounted lens entry, or null when bare or the lens file is gone. */
    public com.oculifelis.fulgurum.content.CairnLenses.Lens lens() {
        return com.oculifelis.fulgurum.content.CairnLenses.forItem(lensItem);
    }

    public net.minecraft.core.Direction lensFace() {
        return lensFace;
    }

    /** Mounts a lens on a face (a sphere lens always sits on top) and returns the lens it replaced. */
    public ItemStack mountLens(ItemStack stack, net.minecraft.core.Direction face) {
        com.oculifelis.fulgurum.content.CairnLenses.Lens lens = com.oculifelis.fulgurum.content.CairnLenses.forStack(stack);
        if (lens == null) return ItemStack.EMPTY;
        ItemStack previous = removeLens();
        lensItem = lens.item();
        lensFace = lens.corridor() && face != null ? face : net.minecraft.core.Direction.UP;
        sync();
        return previous;
    }

    public ItemStack removeLens() {
        if (lensItem == null) return ItemStack.EMPTY;
        ItemStack out = com.oculifelis.fulgurum.content.CairnLenses.stackOf(lensItem);
        lensItem = null;
        lensFace = net.minecraft.core.Direction.UP;
        sync();
        return out;
    }

    public boolean hasLens() {
        return lensItem != null;
    }

    /** The corridor box when a corridor lens is mounted, else null. */
    public net.minecraft.world.phys.AABB corridorBox() {
        com.oculifelis.fulgurum.content.CairnLenses.Lens lens = lens();
        if (lens == null || !lens.corridor()) return null;
        return com.oculifelis.fulgurum.content.CairnLenses.corridorBoxOfLength(worldPosition, lensFace, lens, corridorLength());
    }

    /** Corridor beam length: the lens length, cut short at the first salt-glazed blocker on the beam's axis. */
    public int corridorLength() {
        com.oculifelis.fulgurum.content.CairnLenses.Lens lens = lens();
        if (lens == null) return 0;
        int len = com.oculifelis.fulgurum.content.CairnLenses.corridorLength(lens, effectiveRadius());
        if (level == null || !com.oculifelis.fulgurum.content.WardGlaze.checkCorridors()) return len;
        return com.oculifelis.fulgurum.content.WardGlaze.truncatedLength(level, worldPosition, lensFace, len);
    }

    /** True when this cairn's field holds the block at {@code pos}. */
    public boolean covers(BlockPos pos) {
        net.minecraft.world.phys.AABB box = corridorBox();
        if (box != null) return box.contains(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        int r = effectiveRadius();
        if (worldPosition.distSqr(pos) > (double) r * r) return false;
        return !(level != null && com.oculifelis.fulgurum.content.WardGlaze.checkSpheres()
            && com.oculifelis.fulgurum.content.WardGlaze.lineBlocked(level, worldPosition, net.minecraft.world.phys.Vec3.atCenterOf(pos), pos));
    }

    /** True when this cairn's field holds an entity: a corridor tests the entity's whole box. */
    public boolean covers(net.minecraft.world.entity.Entity entity) {
        net.minecraft.world.phys.AABB box = corridorBox();
        if (box != null) return box.intersects(entity.getBoundingBox());
        int r = effectiveRadius();
        if (worldPosition.distSqr(entity.blockPosition()) > (double) r * r) return false;
        net.minecraft.world.phys.Vec3 centre = entity.getBoundingBox().getCenter();
        return !(level != null && com.oculifelis.fulgurum.content.WardGlaze.checkSpheres()
            && com.oculifelis.fulgurum.content.WardGlaze.lineBlocked(level, worldPosition, centre, BlockPos.containing(centre)));
    }

    /** +2 for each Reaction Pedestal within 2 blocks holding a shard or core of this cairn's reaction, capped at +4. */
    public int pedestalBonus() {
        if (reactionId == null || level == null) return 0;
        if (pedestalBonus < 0) {
            int bonus = 0;
            for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-PEDESTAL_REACH, -PEDESTAL_REACH, -PEDESTAL_REACH),
                worldPosition.offset(PEDESTAL_REACH, PEDESTAL_REACH, PEDESTAL_REACH))) {
                if (level.getBlockEntity(p) instanceof ReactionPedestalBlockEntity pedestal) {
                    ItemStack item = pedestal.item();
                    if ((item.is(FulgurumItems.REACTION_SHARD.get()) || item.is(FulgurumItems.TEMPERED_CORE.get()))
                        && reactionId.equals(FulgurumItems.reactionId(item))) {
                        bonus += PEDESTAL_STEP;
                        if (bonus >= PEDESTAL_CAP) break;
                    }
                }
            }
            pedestalBonus = Math.min(PEDESTAL_CAP, bonus);
        }
        return pedestalBonus;
    }

    /** A pedestal at {@code pos} changed; cairns within reach work their bonus out again next time. */
    public static void pedestalsChanged(net.minecraft.world.level.Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-PEDESTAL_REACH, -PEDESTAL_REACH, -PEDESTAL_REACH),
            pos.offset(PEDESTAL_REACH, PEDESTAL_REACH, PEDESTAL_REACH))) {
            if (level.getBlockEntity(p) instanceof WardingCairnBlockEntity cairn) cairn.pedestalBonus = -1;
        }
    }

    public static final int MAX_CHAIN_LINKS = 3;

    /**
     * The cairn whose rule covers {@code pos} for {@code reactionId}: one in range of its own radius, or one reached
     * through a chain of up to {@link #MAX_CHAIN_LINKS} linked cairns where the last empty cairn is within its relay radius.
     */
    public static WardingCairnBlockEntity findCovering(net.minecraft.world.level.Level level, BlockPos pos, Identifier reactionId) {
        return findCovering(level, pos, reactionId, c -> c.covers(pos));
    }

    /** Same as above for an entity, so a corridor catches any part of a tall mob. */
    public static WardingCairnBlockEntity findCovering(net.minecraft.world.entity.Entity entity, Identifier reactionId) {
        return findCovering(entity.level(), entity.blockPosition(), reactionId, c -> c.covers(entity));
    }

    private static WardingCairnBlockEntity findCovering(net.minecraft.world.level.Level level, BlockPos pos, Identifier reactionId,
                                                        java.util.function.Predicate<WardingCairnBlockEntity> inField) {
        if (reactionId == null) return null;
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        java.util.List<BlockPos> near = ChunkBlockIndex.CAIRNS.findWithin(level, pos, MAX_QUERY_RADIUS);
        for (BlockPos cairnPos : near) {
            if (level.getBlockEntity(cairnPos) instanceof WardingCairnBlockEntity c
                && c.hasRule(reactionId)
                && inField.test(c)) {
                return c;
            }
        }
        if (entry == null || entry.cairn().linkRange() <= 0 || entry.cairn().relayRadius() <= 0) return null;
        int link = entry.cairn().linkRange();
        double relay = entry.cairn().relayRadius();
        for (BlockPos start : near) {
            if (start.distSqr(pos) > relay * relay) continue;
            if (!(level.getBlockEntity(start) instanceof WardingCairnBlockEntity first) || first.reactionId() != null) continue;
            java.util.Set<BlockPos> seen = new java.util.HashSet<>();
            seen.add(start);
            java.util.List<BlockPos> frontier = new java.util.ArrayList<>();
            frontier.add(start);
            for (int hop = 0; hop < MAX_CHAIN_LINKS && !frontier.isEmpty(); hop++) {
                java.util.List<BlockPos> next = new java.util.ArrayList<>();
                for (BlockPos from : frontier) {
                    for (BlockPos other : ChunkBlockIndex.CAIRNS.findWithin(level, from, link)) {
                        if (!seen.add(other)) continue;
                        if (!(level.getBlockEntity(other) instanceof WardingCairnBlockEntity c)) continue;
                        if (c.hasRule(reactionId)) return c;
                        if (c.reactionId() == null) next.add(other);
                    }
                }
                frontier = next;
            }
        }
        return null;
    }

    public double effectiveDamageMultiplier() {
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        double base = entry != null ? entry.cairn().damageMultiplier() : 1.0;
        double scale = tempered ? 1.5 : 1.0;
        com.oculifelis.fulgurum.content.CairnLenses.Lens lens = lens();
        if (lens != null && lens.potencyBonus() > 0) scale += lens.potencyBonus() * lens.potencyStep();
        return 1.0 + (base - 1.0) * scale;
    }

    public ItemStack socketCrystal(Identifier id, boolean isTempered) {
        return socketCrystal(id, isTempered, com.oculifelis.fulgurum.api.ShardGradeHelper.FLAWED);
    }

    public ItemStack socketCrystal(Identifier id, boolean isTempered, String crystalGrade) {
        ItemStack previous = removeCrystal();
        this.reactionId = id;
        this.tempered = isTempered;
        this.grade = crystalGrade == null ? com.oculifelis.fulgurum.api.ShardGradeHelper.FLAWED : crystalGrade;
        sync();
        return previous;
    }

    public ItemStack removeCrystal() {
        if (reactionId == null) return ItemStack.EMPTY;
        ItemStack out = tempered ? FulgurumItems.createCore(reactionId, 1) : FulgurumItems.createShard(reactionId, 1);
        com.oculifelis.fulgurum.api.ShardGradeHelper.setGrade(out, grade);
        if (phase != null) out.set(com.oculifelis.fulgurum.registry.FulgurumComponents.PHASE_TUNED.get(), phase);
        phase = null;
        reactionId = null;
        tempered = false;
        grade = com.oculifelis.fulgurum.api.ShardGradeHelper.FLAWED;
        sync();
        return out;
    }

    private void sync() {
        pedestalBonus = -1;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("reaction", reactionId == null ? "" : reactionId.toString());
        out.putBoolean("tempered", tempered);
        out.putString("grade", grade);
        if (phase != null) out.putString("phase", phase.toString());
        if (lensItem != null) {
            out.putString("lens", lensItem.toString());
            out.putString("lens_face", lensFace.getSerializedName());
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String raw = in.getStringOr("reaction", "");
        reactionId = raw.isEmpty() ? null : Identifier.parse(raw);
        tempered = in.getBooleanOr("tempered", false);
        grade = in.getStringOr("grade", com.oculifelis.fulgurum.api.ShardGradeHelper.FLAWED);
        String ph = in.getStringOr("phase", "");
        phase = ph.isEmpty() ? null : Identifier.tryParse(ph);
        String lens = in.getStringOr("lens", "");
        lensItem = lens.isEmpty() ? null : Identifier.parse(lens);
        net.minecraft.core.Direction face = net.minecraft.core.Direction.byName(in.getStringOr("lens_face", "up"));
        lensFace = face == null ? net.minecraft.core.Direction.UP : face;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithFullMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
