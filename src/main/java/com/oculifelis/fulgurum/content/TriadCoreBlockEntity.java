package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.JadeInfo;
import com.oculifelis.fulgurum.world.WardingCairnBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Triad Core (week 26): holds a second reaction crystal and one filter for the Warding Cairn below it. */
public class TriadCoreBlockEntity extends DeviceBlockEntity implements JadeInfo {
    @Nullable private Identifier secondary;
    private boolean tempered;
    private ItemStack crystalStack = ItemStack.EMPTY;
    private String grade = ShardGradeHelper.FLAWED;
    @Nullable private Identifier filterItem;
    private boolean secondaryOn = true;
    private long lastToggle = Long.MIN_VALUE / 2;

    public TriadCoreBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.TRIAD_CORE_BE.get(), pos, state);
    }

    @Override
    protected ChunkBlockIndex index() {
        return ChunkBlockIndex.TRIADS;
    }

    @Nullable
    public Identifier secondary() {
        return secondary;
    }

    public boolean tempered() {
        return tempered;
    }

    public boolean secondaryOn() {
        return secondaryOn;
    }

    /** The cairn straight below, or null. */
    @Nullable
    public WardingCairnBlockEntity cairn() {
        if (level == null) return null;
        return level.getBlockEntity(worldPosition.below()) instanceof WardingCairnBlockEntity c ? c : null;
    }

    public boolean pedestalBase() {
        return level != null && level.getBlockState(worldPosition.below(2)).is(FulgurumContent.BASALT_PEDESTAL.get());
    }

    /** Why the column does not work, as a lang key, or null when it is harmonized. */
    @Nullable
    public String dormantReason() {
        WardingCairnBlockEntity c = cairn();
        if (c == null) return "jade.fulgurum.triad_no_cairn";
        if (TriadCores.requirePedestal() && !pedestalBase()) return "jade.fulgurum.triad_no_pedestal";
        if (c.reactionId() == null) return "jade.fulgurum.triad_no_primary";
        if (c.hasLens() && !TriadCores.allowLenses()) return "jade.fulgurum.triad_lens";
        return null;
    }

    public boolean harmonized() {
        return dormantReason() == null;
    }

    public String filterKind() {
        return filterItem == null ? TriadCores.NONE : TriadCores.filterKind(filterStack());
    }

    public ItemStack filterStack() {
        if (filterItem == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.getOptional(filterItem).orElse(null);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Whether the second rule runs now, with night given so tests need no clock. */
    public boolean secondaryActive(boolean night) {
        if (secondary == null || !harmonized()) return false;
        return TriadCores.secondaryRuns(filterKind(), secondaryOn, night, PhaseSteeping.lunar(level));
    }

    public boolean secondaryActive() {
        return secondaryActive(PhaseSteeping.nightHere(level));
    }

    /** Whether the column's rules leave this entity alone (guest filter). */
    public boolean exempts(net.minecraft.world.entity.Entity e) {
        return harmonized() && TriadCores.GUEST.equals(filterKind()) && TriadCores.isGuest(e);
    }

    /** The second rule's damage multiplier, scaled like a cairn without a lens. */
    public double secondaryDamageMultiplier() {
        ReactionEntry entry = FulgurumTables.reaction(secondary);
        double base = entry != null ? entry.cairn().damageMultiplier() : 1.0;
        return 1.0 + (base - 1.0) * (tempered ? 1.5 : 1.0);
    }

    /** Sockets a crystal. Returns the crystal it replaced, or null when refused because it matches the cairn's rule. */
    @Nullable
    public ItemStack socket(Identifier id, boolean isTempered, String crystalGrade) {
        ItemStack stack = isTempered ? FulgurumItems.createCore(id, 1) : FulgurumItems.createShard(id, 1);
        ShardGradeHelper.setGrade(stack, crystalGrade == null ? ShardGradeHelper.FLAWED : crystalGrade);
        return socket(stack);
    }

    @Nullable
    public ItemStack socket(ItemStack stack) {
        Identifier id = FulgurumItems.reactionId(stack);
        if (id == null || (!stack.is(FulgurumItems.REACTION_SHARD.get()) && !stack.is(FulgurumItems.TEMPERED_CORE.get()))) return null;
        WardingCairnBlockEntity c = cairn();
        if (TriadCores.forbidDuplicates() && c != null && id.equals(c.reactionId())) return null;
        ItemStack previous = removeCrystal();
        secondary = id;
        tempered = stack.is(FulgurumItems.TEMPERED_CORE.get());
        grade = ShardGradeHelper.getGrade(stack);
        crystalStack = stack.copyWithCount(1);
        secondaryOn = true;
        sync();
        return previous;
    }

    public ItemStack removeCrystal() {
        if (secondary == null) return ItemStack.EMPTY;
        ItemStack out = crystalStack;
        if (out.isEmpty()) {
            out = tempered ? FulgurumItems.createCore(secondary, 1) : FulgurumItems.createShard(secondary, 1);
            ShardGradeHelper.setGrade(out, grade);
        }
        crystalStack = ItemStack.EMPTY;
        secondary = null;
        tempered = false;
        grade = ShardGradeHelper.FLAWED;
        sync();
        return out;
    }

    /** Sets the filter and returns the one it replaced. */
    public ItemStack setFilter(ItemStack stack) {
        ItemStack previous = removeFilter();
        filterItem = BuiltInRegistries.ITEM.getKey(stack.getItem());
        secondaryOn = true;
        sync();
        return previous;
    }

    public ItemStack removeFilter() {
        ItemStack out = filterStack();
        filterItem = null;
        secondaryOn = true;
        sync();
        return out;
    }

    /** A bell rang nearby: flips the second rule when a bell filter is set and the cooldown is over. */
    public boolean bellToggle() {
        if (level == null || !TriadCores.BELL.equals(filterKind()) || secondary == null) return false;
        long now = level.getGameTime();
        if (now - lastToggle < TriadCores.bellCooldown()) return false;
        lastToggle = now;
        secondaryOn = !secondaryOn;
        sync();
        return true;
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (stack.is(FulgurumItems.REACTION_SHARD.get()) || stack.is(FulgurumItems.TEMPERED_CORE.get())) {
            Identifier id = FulgurumItems.reactionId(stack);
            if (id == null) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ItemStack prev = socket(stack);
            if (prev == null) {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.triad_duplicate"));
                return InteractionResult.SUCCESS;
            }
            stack.consume(1, player);
            if (!prev.isEmpty()) give(player, prev);
            level.playSound(null, worldPosition, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.8F, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.triad_socketed", id.getPath()));
            return InteractionResult.SUCCESS;
        }
        if (!TriadCores.filterKind(stack).isEmpty()) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ItemStack prev = setFilter(stack);
            stack.consume(1, player);
            if (!prev.isEmpty()) give(player, prev);
            level.playSound(null, worldPosition, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.7F, 1.2F);
            return InteractionResult.SUCCESS;
        }
        if (stack.isEmpty() && player.isShiftKeyDown() && filterItem != null) {
            if (!level.isClientSide()) give(player, removeFilter());
            return InteractionResult.SUCCESS;
        }
        if (stack.isEmpty() && secondary != null) {
            if (!level.isClientSide()) {
                give(player, removeCrystal());
                level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public int comparator() {
        if (!harmonized()) return 0;
        return secondaryActive() ? 15 : 7;
    }

    @Override
    public void dropContents() {
        drop(removeCrystal());
        drop(removeFilter());
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        String reason = dormantReason();
        out.accept(reason == null
            ? Component.translatable("jade.fulgurum.triad_harmonized").withStyle(ChatFormatting.AQUA)
            : Component.translatable(reason).withStyle(ChatFormatting.GRAY));
        WardingCairnBlockEntity c = cairn();
        if (c != null && c.reactionId() != null) {
            out.accept(Component.translatable("jade.fulgurum.triad_primary", c.reactionId().getPath()));
        }
        if (secondary != null) {
            out.accept(Component.translatable(secondaryActive() ? "jade.fulgurum.triad_secondary" : "jade.fulgurum.triad_secondary_idle",
                secondary.getPath()));
        }
        if (c != null && reason == null) {
            out.accept(Component.translatable("jade.fulgurum.triad_radius", c.effectiveRadius(), TriadCores.hardMax()));
        }
        ItemStack f = filterStack();
        if (!f.isEmpty()) out.accept(Component.translatable("jade.fulgurum.triad_filter", f.getHoverName()));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("secondary", secondary == null ? "" : secondary.toString());
        if (!crystalStack.isEmpty()) out.store("crystal", ItemStack.CODEC, crystalStack);
        out.putBoolean("tempered", tempered);
        out.putString("grade", grade);
        out.putString("filter", filterItem == null ? "" : filterItem.toString());
        out.putBoolean("secondary_on", secondaryOn);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String raw = in.getStringOr("secondary", "");
        secondary = raw.isEmpty() ? null : Identifier.tryParse(raw);
        crystalStack = in.read("crystal", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        tempered = in.getBooleanOr("tempered", false);
        grade = in.getStringOr("grade", ShardGradeHelper.FLAWED);
        String f = in.getStringOr("filter", "");
        filterItem = f.isEmpty() ? null : Identifier.tryParse(f);
        secondaryOn = in.getBooleanOr("secondary_on", true);
    }
}
