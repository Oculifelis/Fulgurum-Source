package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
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
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** A placed Shatter Salt strip: keeps the reaction its salt came from and checks for a mob on it a few times a second. */
public class ShatterSaltBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private @Nullable Identifier reaction;

    public ShatterSaltBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.SHATTER_SALT_BE.get(), pos, state);
    }

    public @Nullable Identifier reaction() {
        return reaction;
    }

    public void setReaction(@Nullable Identifier id) {
        reaction = id;
        sync();
    }

    public ItemStack asItem() {
        ItemStack out = new ItemStack(FulgurumContent.SHATTER_SALT_ITEM.get());
        if (reaction != null) out.set(FulgurumComponents.REACTION_ID.get(), reaction);
        return out;
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (!(level instanceof ServerLevel sl)) return;
        if ((sl.getGameTime() + worldPosition.asLong()) % ShatterSalts.checkInterval() != 0) return;
        ShatterSalts.tryTrigger(sl, worldPosition);
    }

    /** An empty hand sweeps the strip back up as an item. */
    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null || !stack.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack out = asItem();
        level.removeBlock(worldPosition, false);
        give(player, out);
        level.playSound(null, worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 1.3F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        AmpouleEntry entry = ShatterSalts.element(reaction);
        if (entry != null) out.accept(Component.translatable("jade.fulgurum.shatter_salt", Component.translatable(entry.nameKey())));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        reaction = components.get(FulgurumComponents.REACTION_ID.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (reaction != null) components.set(FulgurumComponents.REACTION_ID.get(), reaction);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("reaction");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (reaction != null) out.store("reaction", Identifier.CODEC, reaction);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        reaction = in.read("reaction", Identifier.CODEC).orElse(null);
    }
}
