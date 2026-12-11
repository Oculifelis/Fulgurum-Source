package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Spice Rack (week 15). Six salt jars on a wall, top row first. A salt in hand fills the jar clicked (or the first free
 * one). An empty hand on a jar swaps it with the salt in a Salt Mill within {@code spice_rack_link_radius}; with no mill
 * near, or while sneaking, the jar comes off the rack.
 */
public class SpiceRackBlockEntity extends DeviceBlockEntity implements JadeInfo {
    public static final int CAPACITY = 6;
    private final List<ItemStack> jars = new ArrayList<>();

    public SpiceRackBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.SPICE_RACK_BE.get(), pos, state);
    }

    public int count() {
        return jars.size();
    }

    public ItemStack jar(int i) {
        return i >= 0 && i < jars.size() ? jars.get(i) : ItemStack.EMPTY;
    }

    public static boolean allowed(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Seasoning.rackSalts());
    }

    /** Puts the stack in jar i if it holds the same salt, else in a new jar. Returns how many went in. */
    public int insert(int i, ItemStack stack) {
        if (!allowed(stack)) return 0;
        ItemStack target = jar(i);
        if (target.isEmpty() || !ItemStack.isSameItemSameComponents(target, stack)) {
            target = ItemStack.EMPTY;
            for (ItemStack j : jars) {
                if (ItemStack.isSameItemSameComponents(j, stack) && j.getCount() < j.getMaxStackSize()) {
                    target = j;
                    break;
                }
            }
        }
        int n;
        if (!target.isEmpty()) {
            n = Math.min(stack.getCount(), target.getMaxStackSize() - target.getCount());
            target.grow(n);
        } else {
            if (jars.size() >= CAPACITY) return 0;
            n = stack.getCount();
            jars.add(stack.copyWithCount(n));
        }
        if (n > 0) changed();
        return n;
    }

    public ItemStack take(int i) {
        if (i < 0 || i >= jars.size()) return ItemStack.EMPTY;
        ItemStack out = jars.remove(i);
        changed();
        return out;
    }

    /** The nearest Salt Mill within the link radius, or null. */
    public SaltMillBlockEntity nearbyMill() {
        if (level == null) return null;
        int r = Seasoning.linkRadius();
        SaltMillBlockEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-r, -r, -r), worldPosition.offset(r, r, r))) {
            if (level.getBlockEntity(p) instanceof SaltMillBlockEntity mill) {
                double d = p.distSqr(worldPosition);
                if (d < bestD) {
                    bestD = d;
                    best = mill;
                }
            }
        }
        return best;
    }

    /** Swaps jar i with the salt in the nearby mill. False when no mill is near or the jar holds a salt the mill can't grind. */
    public boolean swapWithMill(int i) {
        SaltMillBlockEntity mill = nearbyMill();
        ItemStack jar = jar(i);
        if (mill == null || jar.isEmpty() || !Seasoning.isSalt(jar)) return false;
        ItemStack back = mill.swapSalt(jar.copy());
        if (back.isEmpty()) jars.remove(i);
        else jars.set(i, back);
        changed();
        return true;
    }

    /** Which jar a hit lands on, from its spot on the front of the rack. */
    public int jarAt(Vec3 hit) {
        double wx = hit.x - worldPosition.getX() - 0.5;
        double wz = hit.z - worldPosition.getZ() - 0.5;
        double wy = hit.y - worldPosition.getY();
        Direction f = getBlockState().hasProperty(DeviceBlock.FACING) ? getBlockState().getValue(DeviceBlock.FACING) : Direction.NORTH;
        double mx = switch (f) {
            case EAST -> 0.5 + wz;
            case SOUTH -> 0.5 - wx;
            case WEST -> 0.5 - wz;
            default -> 0.5 + wx;
        };
        int col = mx < 0.34 ? 0 : mx < 0.66 ? 1 : 2;
        int row = wy >= 0.5 ? 0 : 1;
        return Math.min(row * 3 + col, Math.max(0, jars.size() - 1));
    }

    private void changed() {
        if (level != null && !level.isClientSide()) {
            BlockState s = getBlockState();
            if (s.hasProperty(SpiceRackBlock.JARS) && s.getValue(SpiceRackBlock.JARS) != jars.size()) {
                level.setBlock(worldPosition, s.setValue(SpiceRackBlock.JARS, jars.size()), 3);
            }
        }
        sync();
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        int i = jarAt(hit.getLocation());
        if (allowed(stack)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            int n = insert(i, stack);
            if (n == 0) player.sendOverlayMessage(Component.translatable("message.fulgurum.rack_full"));
            else if (!player.getAbilities().instabuild) stack.shrink(n);
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty() || jars.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!player.isShiftKeyDown() && swapWithMill(i)) {
            level.playSound(null, worldPosition, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.5F, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.rack_swapped"));
            return InteractionResult.SUCCESS;
        }
        give(player, take(i));
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        return Math.round(15.0F * jars.size() / CAPACITY);
    }

    @Override
    public void dropContents() {
        for (ItemStack s : jars) drop(s);
        jars.clear();
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        out.accept(Component.translatable("jade.fulgurum.rack_jars", jars.size(), CAPACITY));
        for (ItemStack s : jars) {
            out.accept(Component.translatable("jade.fulgurum.rack_jar", s.getHoverName(), s.getCount())
                .withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("jars", ItemStack.CODEC.listOf(), List.copyOf(jars));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        jars.clear();
        jars.addAll(in.read("jars", ItemStack.CODEC.listOf()).orElse(List.of()));
    }
}
