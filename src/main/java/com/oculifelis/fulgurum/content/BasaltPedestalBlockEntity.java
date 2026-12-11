package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/** Basalt Pedestal (week 24): an optional coolant tank that a ward above sips from while it is working. */
public class BasaltPedestalBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private String coolant = CoreStabilizers.DRY;
    private int tankMb;
    private int sip;

    public BasaltPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.BASALT_PEDESTAL_BE.get(), pos, state);
    }

    public String coolant() {
        return tankMb > 0 ? coolant : CoreStabilizers.DRY;
    }

    public int tankMb() {
        return tankMb;
    }

    public double reduction() {
        return CoreStabilizers.reductionFor(coolant());
    }

    /** Pours coolant in; a different coolant only goes into an empty tank. Returns false when it does not fit. */
    public boolean fill(String kind, int mb) {
        if (tankMb > 0 && !kind.equals(coolant)) return false;
        if (tankMb + mb > CoreStabilizers.capacity()) return false;
        coolant = kind;
        tankMb += mb;
        sync();
        return true;
    }

    /** Whether the ward on top is a supported ward that is working right now. */
    public boolean wardActive() {
        if (level == null) return false;
        BlockPos up = worldPosition.above();
        if (!level.getBlockState(up).is(CoreStabilizers.WARDS)) return false;
        var be = level.getBlockEntity(up);
        if (be instanceof WarmingCairnBlockEntity cairn) return cairn.lit();
        if (be instanceof WardGateJambBlockEntity jamb) return jamb.hasCore() || (jamb.partner() != null && jamb.partner().hasCore());
        return false;
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (tankMb <= 0 || !wardActive()) return;
        if (++sip < CoreStabilizers.sipInterval()) return;
        sip = 0;
        tankMb--;
        if (tankMb <= 0) {
            tankMb = 0;
            coolant = CoreStabilizers.DRY;
        }
        sync();
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        boolean free = player.getAbilities().instabuild;
        if (stack.is(Items.WATER_BUCKET)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (fill(CoreStabilizers.WATER, CoreStabilizers.bucketMb())) {
                if (!free) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.pedestal_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (PhaseSteeping.brineOf(stack) != null) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (fill(CoreStabilizers.BRINE, CoreStabilizers.brineItemMb())) {
                if (!free) {
                    ItemStack left = PhaseSteeping.emptied(stack);
                    stack.shrink(1);
                    if (!left.isEmpty()) {
                        if (stack.isEmpty()) player.setItemInHand(hand, left);
                        else if (!player.getInventory().add(left)) player.drop(left, false);
                    }
                }
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.pedestal_full"));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public int comparator() {
        return tankMb <= 0 ? 0 : Math.max(1, Math.round(15.0F * tankMb / CoreStabilizers.capacity()));
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (level == null) return;
        BlockPos up = worldPosition.above();
        out.accept(level.getBlockState(up).is(CoreStabilizers.WARDS)
            ? Component.translatable("jade.fulgurum.pedestal_ward", level.getBlockState(up).getBlock().getName())
            : Component.translatable("jade.fulgurum.pedestal_no_ward"));
        out.accept(Component.translatable("jade.fulgurum.pedestal_reduction", Math.round(reduction() * 100)));
        String c = coolant();
        out.accept(c.isEmpty()
            ? Component.translatable("jade.fulgurum.pedestal_dry")
            : Component.translatable("jade.fulgurum.pedestal_coolant", Component.translatable("coolant.fulgurum." + c),
                tankMb, CoreStabilizers.capacity()));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("coolant", coolant);
        out.putInt("tank_mb", tankMb);
        out.putInt("sip", sip);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        coolant = in.getStringOr("coolant", CoreStabilizers.DRY);
        tankMb = in.getIntOr("tank_mb", 0);
        sip = in.getIntOr("sip", 0);
    }
}
