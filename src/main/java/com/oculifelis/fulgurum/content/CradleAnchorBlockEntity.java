package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Cradle Anchor: every few ticks an empty anchor pulls in a dropped Portal Cradle within its capture radius and docks
 * it. Hoppers and pipes can then take the Tempered Cores out from any face; nothing else comes out and nothing goes in.
 * An empty hand takes the docked cradle; clicking with a cradle docks it by hand. The comparator reads the cores.
 */
public class CradleAnchorBlockEntity extends DeviceBlockEntity implements JadeInfo, WorldlyContainer {
    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, 6, 7};
    private ItemStack cradle = ItemStack.EMPTY;
    private int clock;

    public CradleAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.CRADLE_ANCHOR_BE.get(), pos, state);
    }

    public ItemStack cradle() {
        return cradle;
    }

    public boolean docked() {
        return !cradle.isEmpty();
    }

    /** Docks a cradle when the anchor is empty. */
    public boolean dock(ItemStack stack) {
        if (docked() || !PortalCradles.isCradle(stack)) return false;
        setCradle(stack.copyWithCount(1));
        return true;
    }

    private void setCradle(ItemStack stack) {
        cradle = stack;
        if (level != null && !level.isClientSide()) {
            BlockState s = getBlockState();
            if (s.hasProperty(CradleAnchorBlock.DOCKED) && s.getValue(CradleAnchorBlock.DOCKED) != docked()) {
                level.setBlock(worldPosition, s.setValue(CradleAnchorBlock.DOCKED, docked()), 3);
            }
        }
        sync();
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (docked() || !(level instanceof ServerLevel server)) return;
        int interval = Math.max(1, Rules.PORTAL_CRADLE.i("anchor_scan_interval_ticks", 10));
        if (++clock % interval != 0) return;
        double r = Math.max(1.0, Rules.PORTAL_CRADLE.d("anchor_capture_radius", 6.0));
        List<ItemEntity> found = server.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition).inflate(r),
            e -> e.isAlive() && PortalCradles.isCradle(e.getItem()));
        if (found.isEmpty()) return;
        ItemEntity e = found.get(0);
        ItemStack stack = e.getItem().copyWithCount(1);
        e.getItem().shrink(1);
        if (e.getItem().isEmpty()) e.discard();
        setCradle(stack);
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1,
            worldPosition.getZ() + 0.5, 16, 0.2, 0.2, 0.2, 0.02);
        server.playSound(null, worldPosition, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS, 0.7F, 1.0F);
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (PortalCradles.isCradle(stack) && !docked()) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            setCradle(stack.copyWithCount(1));
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty() || !docked()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack out = cradle;
        setCradle(ItemStack.EMPTY);
        give(player, out);
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        if (!docked()) return 0;
        return Math.round(15.0F * PortalCradles.cores(PortalCradles.contents(cradle)) / PortalCradles.maxShards());
    }

    @Override
    public void dropContents() {
        drop(cradle);
        cradle = ItemStack.EMPTY;
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (!docked()) {
            out.accept(Component.translatable("jade.fulgurum.cradle_anchor_empty"));
            return;
        }
        PortalCradles.describe(PortalCradles.contents(cradle), cradle.get(FulgurumComponents.CRADLE_TEMPERED_IN.get()), out);
    }

    // Container view: slots are the docked cradle's contents.

    private ItemStack slot(int i) {
        if (!docked()) return ItemStack.EMPTY;
        List<ItemStack> items = PortalCradles.contents(cradle);
        return i >= 0 && i < items.size() ? items.get(i) : ItemStack.EMPTY;
    }

    @Override
    public int getContainerSize() {
        return PortalCradles.SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return !docked() || PortalCradles.contents(cradle).isEmpty();
    }

    @Override
    public ItemStack getItem(int i) {
        return slot(i);
    }

    @Override
    public ItemStack removeItem(int i, int count) {
        if (!docked()) return ItemStack.EMPTY;
        List<ItemStack> items = PortalCradles.contents(cradle);
        if (i < 0 || i >= items.size()) return ItemStack.EMPTY;
        ItemStack taken = items.get(i).split(count);
        PortalCradles.setContents(cradle, items);
        sync();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        return removeItem(i, slot(i).getCount());
    }

    @Override
    public void setItem(int i, ItemStack stack) {
        if (!docked()) return;
        List<ItemStack> items = PortalCradles.contents(cradle);
        if (i < 0 || i >= PortalCradles.SLOTS) return;
        while (items.size() <= i) items.add(ItemStack.EMPTY);
        items.set(i, stack);
        PortalCradles.setContents(cradle, items);
        sync();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        if (docked()) {
            PortalCradles.setContents(cradle, List.of());
            sync();
        }
    }

    @Override
    public boolean canPlaceItem(int i, ItemStack stack) {
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int i, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) {
        return stack.is(FulgurumItems.TEMPERED_CORE.get());
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!cradle.isEmpty()) out.store("cradle", ItemStack.CODEC, cradle);
        out.putInt("clock", clock);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        cradle = in.read("cradle", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        clock = in.getIntOr("clock", 0);
    }
}
