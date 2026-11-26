package com.oculifelis.fulgurum.world;

import com.oculifelis.fulgurum.registry.FulgurumBlockEntities;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CatcherSpireBlockEntity extends BlockEntity implements Container {
    public static final int MAX_STORED = 64;
    public static final int DEFAULT_RADIUS = 12;

    private Identifier storedReaction;
    private int storedCount;
    private int capturedTotal;

    public CatcherSpireBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumBlockEntities.CATCHER_SPIRE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ChunkBlockIndex.SPIRES.add(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        ChunkBlockIndex.SPIRES.remove(level, worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        ChunkBlockIndex.SPIRES.remove(level, worldPosition);
        super.onChunkUnloaded();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
            ChunkBlockIndex.SPIRES.remove(level, pos);
        }
        super.preRemoveSideEffects(pos, state);
    }

    public boolean tryCapture(Identifier reactionId) {
        if (reactionId == null) return false;
        if (storedReaction == null || storedCount <= 0) {
            storedReaction = reactionId;
            storedCount = 1;
            capturedTotal++;
            sync();
            return true;
        }
        if (storedReaction.equals(reactionId) && storedCount < MAX_STORED) {
            storedCount++;
            capturedTotal++;
            sync();
            return true;
        }
        return false;
    }

    public Identifier storedReaction() {
        return storedReaction;
    }

    public int storedCount() {
        return storedCount;
    }

    public int capturedTotal() {
        return capturedTotal;
    }

    public ItemStack extractAll() {
        if (storedReaction == null || storedCount <= 0) return ItemStack.EMPTY;
        ItemStack out = FulgurumItems.createShard(storedReaction, storedCount);
        storedReaction = null;
        storedCount = 0;
        sync();
        return out;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return storedReaction == null || storedCount <= 0;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot != 0 || isEmpty()) return ItemStack.EMPTY;
        return FulgurumItems.createShard(storedReaction, storedCount);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || isEmpty() || amount <= 0) return ItemStack.EMPTY;
        int taken = Math.min(amount, storedCount);
        ItemStack out = FulgurumItems.createShard(storedReaction, taken);
        storedCount -= taken;
        if (storedCount <= 0) {
            storedCount = 0;
            storedReaction = null;
        }
        sync();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0 || isEmpty()) return ItemStack.EMPTY;
        ItemStack out = FulgurumItems.createShard(storedReaction, storedCount);
        storedReaction = null;
        storedCount = 0;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot != 0) return;
        if (stack.isEmpty() || !stack.is(FulgurumItems.REACTION_SHARD.get())) {
            storedReaction = null;
            storedCount = 0;
        } else {
            Identifier id = FulgurumItems.reactionId(stack);
            if (id != null) {
                storedReaction = id;
                storedCount = Math.min(MAX_STORED, stack.getCount());
            }
        }
        sync();
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        storedReaction = null;
        storedCount = 0;
        sync();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("reaction", storedReaction == null ? "" : storedReaction.toString());
        out.putInt("count", storedCount);
        out.putInt("total", capturedTotal);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String raw = in.getStringOr("reaction", "");
        storedReaction = raw.isEmpty() ? null : Identifier.parse(raw);
        storedCount = in.getIntOr("count", 0);
        capturedTotal = in.getIntOr("total", 0);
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
