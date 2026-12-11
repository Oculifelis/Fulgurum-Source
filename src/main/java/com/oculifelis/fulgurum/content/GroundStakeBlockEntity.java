package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.JadeInfo;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A copper stake that grounds stray reaction energy near it and forwards the charge along Insulated Wire to a linked
 * Reaction Basin, either directly or through other stakes.
 */
public class GroundStakeBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private final List<BlockPos> links = new ArrayList<>();
    private long lastTrigger = Long.MIN_VALUE / 2;

    public GroundStakeBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.GROUND_STAKE_BE.get(), pos, state);
    }

    public static int maxLinks() {
        return Rules.GROUNDING.i("max_links", 3);
    }

    public List<BlockPos> links() {
        return List.copyOf(links);
    }

    public boolean hasLink(BlockPos target) {
        return links.contains(target);
    }

    public boolean addLink(BlockPos target) {
        if (links.size() >= maxLinks() || links.contains(target) || target.equals(worldPosition)) return false;
        links.add(target.immutable());
        sync();
        return true;
    }

    /** Drops a link whose end no longer holds a stake or basin, and returns its wire. */
    public void pruneLink(BlockPos target) {
        if (links.remove(target)) {
            drop(new ItemStack(FulgurumContent.INSULATED_WIRE.get()));
            sync();
        }
    }

    public boolean ready(long gameTime) {
        return gameTime - lastTrigger >= Rules.GROUNDING.i("cooldown_ticks", 15);
    }

    public void trigger(long gameTime) {
        lastTrigger = gameTime;
        setChanged();
    }

    @Override
    protected ChunkBlockIndex index() {
        return ChunkBlockIndex.STAKES;
    }

    @Override
    public void dropContents() {
        if (!links.isEmpty()) drop(new ItemStack(FulgurumContent.INSULATED_WIRE.get(), links.size()));
        links.clear();
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (links.isEmpty()) {
            out.accept(Component.translatable("jade.fulgurum.stake_unlinked"));
        } else {
            for (BlockPos p : links) {
                boolean basin = level != null && level.isLoaded(p) && level.getBlockEntity(p) instanceof ReactionBasinBlockEntity;
                out.accept(Component.translatable("jade.fulgurum.stake_target",
                    Component.translatable(basin ? "block.fulgurum.reaction_basin" : "block.fulgurum.ground_stake"),
                    p.getX(), p.getY(), p.getZ()));
            }
        }
        out.accept(Component.translatable("jade.fulgurum.stake_links", links.size(), maxLinks()));
        boolean ready = level == null || ready(level.getGameTime());
        out.accept(Component.translatable(ready ? "jade.fulgurum.cooldown_ready" : "jade.fulgurum.cooldown_wait"));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("links", links.size());
        for (int i = 0; i < links.size(); i++) out.putLong("link" + i, links.get(i).asLong());
        out.putLong("last_trigger", lastTrigger);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        links.clear();
        int n = in.getIntOr("links", 0);
        for (int i = 0; i < n; i++) links.add(BlockPos.of(in.getLongOr("link" + i, 0L)));
        lastTrigger = in.getLongOr("last_trigger", Long.MIN_VALUE / 2);
    }
}
