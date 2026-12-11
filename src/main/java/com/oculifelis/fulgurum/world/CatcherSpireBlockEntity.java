package com.oculifelis.fulgurum.world;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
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

public class CatcherSpireBlockEntity extends BlockEntity implements Container, JadeInfo {
    public static final int MAX_STORED = 64;
    public static final int DEFAULT_RADIUS = 12;

    private Identifier storedReaction;
    private int storedCount;
    private int capturedTotal;
    private final int[] grades = new int[3];
    private int lastPure;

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
        return tryCapture(reactionId, 1);
    }

    /** Stores {@code count} shards of the reaction, each rolled for a purity grade; false when it holds another reaction or is full. */
    public boolean tryCapture(Identifier reactionId, int count) {
        return tryCapture(reactionId, count, 0.0);
    }

    /** True when this spire could take shards of the reaction now. */
    public boolean accepts(Identifier reactionId) {
        return reactionId != null && (storedReaction == null || storedCount <= 0
            || (storedReaction.equals(reactionId) && storedCount < MAX_STORED));
    }

    /** As {@link #tryCapture(Identifier, int)}, with an extra chance of a pure grade per shard (Spire Conduits). */
    public boolean tryCapture(Identifier reactionId, int count, double extraPure) {
        if (reactionId == null || count <= 0) return false;
        if (storedReaction != null && storedCount > 0 && (!storedReaction.equals(reactionId) || storedCount >= MAX_STORED)) {
            return false;
        }
        if (storedReaction == null || storedCount <= 0) {
            storedReaction = reactionId;
            java.util.Arrays.fill(grades, 0);
            storedCount = 0;
        }
        int added = Math.min(MAX_STORED - storedCount, count);
        lastPure = 0;
        for (int i = 0; i < added; i++) {
            String g = level == null ? ShardGradeHelper.FLAWED : ShardGradeHelper.roll(level.getRandom(), ShardGradeHelper.CATCHER_SPIRE,
                level.isThundering(), extraPure);
            if (i == 0) g = ShardGradeHelper.consumeStormPrime(this, g);
            grades[ShardGradeHelper.index(g)]++;
            if (ShardGradeHelper.PURE.equals(g)) lastPure++;
        }
        storedCount += added;
        capturedTotal += added;
        sync();
        return true;
    }

    /** Adds shards of one known grade, used by tests and by lenses that fix the grade. */
    public boolean tryCaptureGraded(Identifier reactionId, String grade, int count) {
        if (reactionId == null || count <= 0) return false;
        if (storedReaction != null && storedCount > 0 && (!storedReaction.equals(reactionId) || storedCount >= MAX_STORED)) {
            return false;
        }
        if (storedReaction == null || storedCount <= 0) {
            storedReaction = reactionId;
            java.util.Arrays.fill(grades, 0);
            storedCount = 0;
        }
        int added = Math.min(MAX_STORED - storedCount, count);
        String first = ShardGradeHelper.consumeStormPrime(this, grade);
        grades[ShardGradeHelper.index(first)]++;
        grades[ShardGradeHelper.index(grade)] += added - 1;
        lastPure = (ShardGradeHelper.PURE.equals(first) ? 1 : 0) + (ShardGradeHelper.PURE.equals(grade) ? added - 1 : 0);
        storedCount += added;
        capturedTotal += added;
        sync();
        return true;
    }

    @Override
    public void jadeLines(java.util.function.Consumer<net.minecraft.network.chat.Component> out) {
        if (level == null) return;
        int n = com.oculifelis.fulgurum.content.SpireExtenders.conduitsUp(level, worldPosition)
            + com.oculifelis.fulgurum.content.SpireExtenders.conduitsDown(level, worldPosition);
        if (n <= 0) return;
        out.accept(net.minecraft.network.chat.Component.translatable("jade.fulgurum.spire_extension", n,
            com.oculifelis.fulgurum.content.SpireExtenders.maxConduits()));
        out.accept(net.minecraft.network.chat.Component.translatable("jade.fulgurum.spire_pure_bonus",
            (int) Math.round(com.oculifelis.fulgurum.content.SpireExtenders.pureBonus(n) * 100)));
    }

    /** Pure shards added by the last catch (Breather Siphon). */
    public int lastPure() {
        return lastPure;
    }

    public Identifier storedReaction() {
        return storedReaction;
    }

    public int storedCount() {
        return storedCount;
    }

    public int storedOfGrade(String grade) {
        return grades[ShardGradeHelper.index(grade)];
    }

    public int capturedTotal() {
        return capturedTotal;
    }

    private ItemStack gradedStack(int slot, int count) {
        return ShardGradeHelper.setGrade(FulgurumItems.createShard(storedReaction, count), ShardGradeHelper.ORDER.get(slot));
    }

    /** Every stored shard, one stack per grade, emptying the spire. */
    public java.util.List<ItemStack> extractAll() {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        if (storedReaction == null || storedCount <= 0) return out;
        for (int i = 0; i < 3; i++) {
            if (grades[i] > 0) out.add(gradedStack(i, grades[i]));
        }
        clearStored();
        sync();
        return out;
    }

    private void clearStored() {
        storedReaction = null;
        storedCount = 0;
        java.util.Arrays.fill(grades, 0);
    }

    private void recount() {
        storedCount = grades[0] + grades[1] + grades[2];
        if (storedCount <= 0) clearStored();
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean isEmpty() {
        return storedReaction == null || storedCount <= 0;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot < 0 || slot > 2 || isEmpty() || grades[slot] <= 0) return ItemStack.EMPTY;
        return gradedStack(slot, grades[slot]);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot > 2 || isEmpty() || amount <= 0 || grades[slot] <= 0) return ItemStack.EMPTY;
        int taken = Math.min(amount, grades[slot]);
        ItemStack out = gradedStack(slot, taken);
        grades[slot] -= taken;
        recount();
        sync();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot > 2 || isEmpty() || grades[slot] <= 0) return ItemStack.EMPTY;
        ItemStack out = gradedStack(slot, grades[slot]);
        grades[slot] = 0;
        recount();
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot > 2) return;
        if (stack.isEmpty() || !stack.is(FulgurumItems.REACTION_SHARD.get())) {
            grades[slot] = 0;
            recount();
        } else {
            Identifier id = FulgurumItems.reactionId(stack);
            if (id != null && (storedReaction == null || storedReaction.equals(id))) {
                storedReaction = id;
                grades[slot] = stack.getCount();
                recount();
                if (storedCount > MAX_STORED) {
                    grades[slot] -= storedCount - MAX_STORED;
                    recount();
                }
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
        clearStored();
        sync();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("reaction", storedReaction == null ? "" : storedReaction.toString());
        out.putInt("count", storedCount);
        out.putInt("total", capturedTotal);
        out.putInt("clouded", grades[0]);
        out.putInt("flawed", grades[1]);
        out.putInt("pure", grades[2]);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String raw = in.getStringOr("reaction", "");
        storedReaction = raw.isEmpty() ? null : Identifier.parse(raw);
        storedCount = in.getIntOr("count", 0);
        capturedTotal = in.getIntOr("total", 0);
        grades[0] = in.getIntOr("clouded", 0);
        grades[2] = in.getIntOr("pure", 0);
        // Spires saved before grades existed hold flawed shards.
        grades[1] = in.getIntOr("flawed", Math.max(0, storedCount - grades[0] - grades[2]));
        if (storedReaction != null) recount();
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
