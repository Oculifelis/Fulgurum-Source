package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A placed Portal Cradle. Holds up to {@code max_shards_per_cradle} Reaction Shards, one per click. An empty hand takes
 * the last item out; sneaking with an empty hand picks the whole cradle up with its contents. A rising redstone pulse
 * while the cradle touches a Nether or End portal tempers every shard in place. Breaking it keeps the contents in the
 * dropped item.
 */
public class PortalCradleBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private final List<ItemStack> items = new ArrayList<>();
    private @Nullable Identifier temperedIn;
    private boolean powered;

    public PortalCradleBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.PORTAL_CRADLE_BE.get(), pos, state);
    }

    public List<ItemStack> items() {
        return items;
    }

    public @Nullable Identifier temperedIn() {
        return temperedIn;
    }

    /** Adds one shard when there is room. */
    public boolean insert(ItemStack stack) {
        if (!stack.is(FulgurumItems.REACTION_SHARD.get()) || count() >= PortalCradles.maxShards()) return false;
        items.add(stack.copyWithCount(1));
        stack.shrink(1);
        sync();
        return true;
    }

    private int count() {
        return items.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** The cradle as an item, holding what this block holds. */
    public ItemStack asItem() {
        ItemStack out = new ItemStack(FulgurumContent.PORTAL_CRADLE_ITEM.get());
        PortalCradles.setContents(out, items);
        if (temperedIn != null) out.set(FulgurumComponents.CRADLE_TEMPERED_IN.get(), temperedIn);
        return out;
    }

    /** Tempers the contents for the portal beside the cradle. Returns the cores made. */
    public int temperHere() {
        if (!(level instanceof ServerLevel server)) return 0;
        ResourceKey<Level> dim = PortalCradles.portalBeside(level, worldPosition);
        if (dim == null) return 0;
        ItemStack tmp = asItem();
        int made = PortalCradles.temperStack(server, tmp, dim, Vec3.atCenterOf(worldPosition), null);
        if (made <= 0) return 0;
        items.clear();
        items.addAll(PortalCradles.contents(tmp));
        temperedIn = tmp.get(FulgurumComponents.CRADLE_TEMPERED_IN.get());
        sync();
        return made;
    }

    /** Called on neighbour changes; a rising edge tempers. */
    public void redstone(boolean on) {
        if (on && !powered) temperHere();
        if (powered != on) {
            powered = on;
            setChanged();
        }
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (stack.is(FulgurumItems.REACTION_SHARD.get())) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ItemStack from = player.getAbilities().instabuild ? stack.copy() : stack;
            if (!insert(from)) return InteractionResult.FAIL;
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            ItemStack whole = asItem();
            items.clear();
            temperedIn = null;
            level.removeBlock(worldPosition, false);
            give(player, whole);
            level.playSound(null, worldPosition, SoundEvents.BASALT_BREAK, SoundSource.BLOCKS, 0.7F, 1.1F);
            return InteractionResult.SUCCESS;
        }
        if (items.isEmpty()) return InteractionResult.PASS;
        give(player, items.remove(items.size() - 1));
        if (items.isEmpty()) temperedIn = null;
        sync();
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        return Math.round(15.0F * PortalCradles.cores(items) / PortalCradles.maxShards());
    }

    /** Contents leave in the dropped cradle item (loot table copy), so nothing spills here. */
    @Override
    public void dropContents() {}

    @Override
    public void jadeLines(Consumer<Component> out) {
        PortalCradles.describe(items, temperedIn, out);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        items.clear();
        ItemContainerContents c = components.get(FulgurumComponents.CRADLE_CONTENTS.get());
        if (c != null) c.nonEmptyItemCopyStream().forEach(items::add);
        temperedIn = components.get(FulgurumComponents.CRADLE_TEMPERED_IN.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!items.isEmpty()) components.set(FulgurumComponents.CRADLE_CONTENTS.get(), ItemContainerContents.fromItems(items));
        if (temperedIn != null) components.set(FulgurumComponents.CRADLE_TEMPERED_IN.get(), temperedIn);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("items");
        out.discard("tempered_in");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!items.isEmpty()) out.store("items", ItemContainerContents.CODEC, ItemContainerContents.fromItems(items));
        if (temperedIn != null) out.store("tempered_in", Identifier.CODEC, temperedIn);
        out.putBoolean("powered", powered);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        in.read("items", ItemContainerContents.CODEC).ifPresent(c -> c.nonEmptyItemCopyStream().forEach(items::add));
        temperedIn = in.read("tempered_in", Identifier.CODEC).orElse(null);
        powered = in.getBooleanOr("powered", false);
    }
}
