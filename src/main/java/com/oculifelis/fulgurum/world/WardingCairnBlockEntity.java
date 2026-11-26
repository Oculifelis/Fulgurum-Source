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

public class WardingCairnBlockEntity extends BlockEntity {
    public static final int MAX_QUERY_RADIUS = 32;

    private Identifier reactionId;
    private boolean tempered;
    /** Radius added by nearby Reaction Pedestals; -1 until worked out again. Not saved. */
    private int pedestalBonus = -1;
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

    public int effectiveRadius() {
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        int base = entry != null ? entry.cairn().radius() : 8;
        int radius = (tempered ? base * 2 : base) + pedestalBonus();
        return Math.min(MAX_QUERY_RADIUS, radius);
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

    public double effectiveDamageMultiplier() {
        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        double base = entry != null ? entry.cairn().damageMultiplier() : 1.0;
        if (!tempered) return base;
        return 1.0 + (base - 1.0) * 1.5;
    }

    public ItemStack socketCrystal(Identifier id, boolean isTempered) {
        ItemStack previous = removeCrystal();
        this.reactionId = id;
        this.tempered = isTempered;
        sync();
        return previous;
    }

    public ItemStack removeCrystal() {
        if (reactionId == null) return ItemStack.EMPTY;
        ItemStack out = tempered ? FulgurumItems.createCore(reactionId, 1) : FulgurumItems.createShard(reactionId, 1);
        reactionId = null;
        tempered = false;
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
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String raw = in.getStringOr("reaction", "");
        reactionId = raw.isEmpty() ? null : Identifier.parse(raw);
        tempered = in.getBooleanOr("tempered", false);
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
