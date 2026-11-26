package com.oculifelis.fulgurum.world;

import com.oculifelis.fulgurum.registry.FulgurumBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ReactionAccentBlockEntity extends BlockEntity {
    private Identifier reactionId;

    public ReactionAccentBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumBlockEntities.REACTION_ACCENT.get(), pos, state);
    }

    public Identifier reactionId() {
        return reactionId;
    }

    public void setReaction(Identifier id) {
        this.reactionId = id;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("reaction", reactionId == null ? "" : reactionId.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String raw = in.getStringOr("reaction", "");
        reactionId = raw.isEmpty() ? null : Identifier.parse(raw);
        if (level != null && level.isClientSide()) {
            // Colour comes from the block entity, so the chunk section is redrawn when it arrives.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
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
