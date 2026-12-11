package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/**
 * Remembers the one cap this cap is linked to. Links are made when a cap is placed and cleared when either cap is
 * broken. A partner in an unloaded chunk is kept but not used, so the spire below works alone.
 */
public class BrassLinkCapBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private BlockPos partner;

    public BrassLinkCapBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.BRASS_LINK_CAP_BE.get(), pos, state);
    }

    @Override
    protected ChunkBlockIndex index() {
        return ChunkBlockIndex.LINK_CAPS;
    }

    public BlockPos partner() {
        return partner;
    }

    void setPartner(BlockPos p) {
        partner = p;
        sync();
    }

    /** The partner's block entity when it is loaded, still a cap and still linked back here; else null. */
    public BrassLinkCapBlockEntity linkedPartner() {
        if (level == null || partner == null || !level.isLoaded(partner)) return null;
        if (level.getBlockEntity(partner) instanceof BrassLinkCapBlockEntity other && worldPosition.equals(other.partner)) {
            return other;
        }
        return null;
    }

    /** True when this cap may take a new partner: none yet, or one that is gone or linked elsewhere. */
    boolean free() {
        if (partner == null) return true;
        if (level == null || !level.isLoaded(partner)) return false;
        return linkedPartner() == null;
    }

    /** Looks along the four horizontal directions for the nearest free cap at this height and links to it. */
    public void findPartner() {
        if (level == null || level.isClientSide() || !free()) return;
        int max = SpireExtenders.linkMaxDistance();
        for (int dist = 2; dist <= max; dist++) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos p = worldPosition.relative(d, dist);
                if (!level.isLoaded(p)) continue;
                if (level.getBlockEntity(p) instanceof BrassLinkCapBlockEntity other && other.free()) {
                    setPartner(p);
                    other.setPartner(worldPosition);
                    return;
                }
            }
        }
    }

    @Override
    public void dropContents() {
        BrassLinkCapBlockEntity other = linkedPartner();
        partner = null;
        if (other != null) {
            other.setPartner(null);
            other.findPartner();
        }
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        BrassLinkCapBlockEntity other = linkedPartner();
        if (other == null) {
            out.accept(Component.translatable(partner != null ? "jade.fulgurum.link_far" : "jade.fulgurum.link_none"));
        } else if (!SpireExtenders.clearBetween(level, worldPosition, partner)) {
            out.accept(Component.translatable("jade.fulgurum.link_blocked"));
        } else {
            out.accept(Component.translatable("jade.fulgurum.link_partner",
                (int) Math.round(Math.sqrt(worldPosition.distSqr(partner)))));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (partner != null) out.putLong("partner", partner.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        long p = in.getLongOr("partner", Long.MIN_VALUE);
        partner = p == Long.MIN_VALUE ? null : BlockPos.of(p);
    }
}
