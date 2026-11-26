package com.oculifelis.fulgurum.world;

import com.fundamentum.port.FId;
import com.fundamentum.port.FVanilla;
import com.fundamentum.multiblock.Multiblocks;
import com.oculifelis.fulgurum.data.BasinTransmutation;
import com.oculifelis.fulgurum.data.CrucibleRecipe;
import com.oculifelis.fulgurum.data.MoonBonus;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumBlockEntities;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;

public class ReactionBasinBlockEntity extends BlockEntity {
    public static final int MAX_HELD = 8;
    public static final FId CRUCIBLE = FId.of("fulgurum", "vitreous_crucible");

    private String primedElement = "";
    private int charges;
    private Identifier heldItemId;
    private int heldItemCount;
    private Identifier heldReactionId;

    public ReactionBasinBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumBlockEntities.REACTION_BASIN.get(), pos, state);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !level.isClientSide()) {
            ItemStack held = takeHeldItem();
            if (!held.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, held);
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    public String primedElement() {
        return primedElement;
    }

    public int charges() {
        return charges;
    }

    public ItemStack heldItem() {
        if (heldItemId == null || heldItemCount <= 0) return ItemStack.EMPTY;
        Item item = FVanilla.item(FId.from(heldItemId));
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, heldItemCount);
        if (heldReactionId != null && (stack.is(FulgurumItems.REACTION_SHARD.get())
            || stack.is(FulgurumItems.REACTION_SALT.get())
            || stack.is(FulgurumItems.TEMPERED_CORE.get()))) {
            stack.set(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get(), heldReactionId);
        }
        return stack;
    }

    public boolean hasHeldItem() {
        return heldItemId != null && heldItemCount > 0;
    }

    /** Puts one of {@code stack} in. A basin holds one item, or up to 8 of the same item for a Vitreous Crucible batch. */
    public boolean placeHeldItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        FId id = FVanilla.idOf(stack.getItem());
        if (id == null) return false;
        Identifier reaction = FulgurumItems.reactionId(stack);
        if (hasHeldItem()) {
            if (heldItemCount >= MAX_HELD || !id.vanilla().equals(heldItemId)
                || !java.util.Objects.equals(reaction, heldReactionId)) return false;
            heldItemCount++;
            sync();
            return true;
        }
        heldItemId = id.vanilla();
        heldItemCount = 1;
        heldReactionId = reaction;
        sync();
        return true;
    }

    /** Whether {@link #placeHeldItem} would take one of {@code stack}. Works on both sides (the held item is synced). */
    public boolean canAccept(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!hasHeldItem()) return true;
        FId id = FVanilla.idOf(stack.getItem());
        return id != null && heldItemCount < MAX_HELD && id.vanilla().equals(heldItemId)
            && java.util.Objects.equals(FulgurumItems.reactionId(stack), heldReactionId);
    }

    public int heldCount() {
        return hasHeldItem() ? heldItemCount : 0;
    }

    /** Whether the Vitreous Crucible frame is built around this basin. Checked only when a reaction happens. */
    public boolean crucibleFormed() {
        return level != null && Multiblocks.match(level, worldPosition, CRUCIBLE) != null;
    }

    public ItemStack takeHeldItem() {
        ItemStack out = heldItem();
        if (!out.isEmpty()) {
            heldItemId = null;
            heldItemCount = 0;
            heldReactionId = null;
            sync();
        }
        return out;
    }

    public void prime(String element, int addCharges) {
        if (element == null || element.isBlank()) return;
        if (primedElement.equals(element)) {
            charges = Math.min(8, charges + addCharges);
        } else {
            primedElement = element;
            charges = Math.min(8, Math.max(1, addCharges));
        }
        sync();
    }

    public void clearPrime() {
        primedElement = "";
        charges = 0;
        sync();
    }

    /**
     * Attempts to react an incoming element against the primed element (or ambient Fundamentum climate).
     * Returns the produced ItemStack (either a BasinTransmutation output or a Reaction Shard), or EMPTY if no reaction matched.
     */
    public ItemStack introduceElement(String incomingElement) {
        if (incomingElement == null || incomingElement.isBlank()) return ItemStack.EMPTY;
        String baseElement = primedElement;
        boolean usedClimate = false;
        if (baseElement.isBlank() && level != null && level.canSeeSky(worldPosition.above())) {
            Optional<String> ambient = FulgurumTables.findAmbientClimateElement(level, worldPosition);
            if (ambient.isPresent() && !ambient.get().equals(incomingElement)) {
                baseElement = ambient.get();
                usedClimate = true;
            }
        }
        if (baseElement.isBlank()) {
            prime(incomingElement, 1);
            return ItemStack.EMPTY;
        }
        if (baseElement.equals(incomingElement)) {
            prime(incomingElement, 1);
            return ItemStack.EMPTY;
        }
        Optional<ReactionEntry> match = FulgurumTables.findReactionForElements(baseElement, incomingElement);
        if (match.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ReactionEntry entry = match.get();
        if (!usedClimate) {
            charges--;
            if (charges <= 0) {
                primedElement = "";
                charges = 0;
            }
        }
        boolean formed = crucibleFormed();
        ItemStack input = heldItem();
        if (!input.isEmpty()) {
            ItemStack made = transmute(entry.reaction(), input, formed);
            if (!made.isEmpty()) {
                sync();
                return made;
            }
        }
        sync();
        return FulgurumItems.createShard(entry.reaction(), shardYield(entry.basinYield(), formed));
    }

    /**
     * Turns the held items into a recipe's output. A formed crucible tries its own recipes first and works the whole held
     * batch; a bare basin works one item. Returns EMPTY when nothing matches.
     */
    private ItemStack transmute(Identifier reaction, ItemStack input, boolean formed) {
        if (formed) {
            Optional<CrucibleRecipe> crucible = FulgurumTables.findCrucibleRecipe(reaction, input);
            if (crucible.isPresent()) {
                CrucibleRecipe recipe = crucible.get();
                Item outItem = FVanilla.item(FId.from(recipe.outputItem()));
                if (outItem != null) {
                    int batch = Math.min(heldItemCount, Math.max(1, recipe.maxBatch()));
                    useHeld(batch);
                    return new ItemStack(outItem, recipe.outputCount() * batch);
                }
            }
        }
        Optional<BasinTransmutation> transmutation = FulgurumTables.findTransmutation(reaction, input);
        if (transmutation.isPresent()) {
            BasinTransmutation recipe = transmutation.get();
            Item outItem = FVanilla.item(FId.from(recipe.outputItem()));
            if (outItem != null) {
                int batch = formed ? heldItemCount : 1;
                useHeld(batch);
                return new ItemStack(outItem, recipe.outputCount() * batch);
            }
        }
        return ItemStack.EMPTY;
    }

    private void useHeld(int count) {
        heldItemCount -= count;
        if (heldItemCount <= 0) {
            heldItemId = null;
            heldItemCount = 0;
            heldReactionId = null;
        }
    }

    /** Shards from one reaction: doubled by a formed crucible, scaled by a special moon (rounded at random), plus a crucible moon bonus. */
    private int shardYield(int base, boolean formed) {
        double amount = base * (formed ? 2.0 : 1.0);
        Optional<MoonBonus> moon = level == null ? Optional.empty() : FulgurumTables.moonBonus(level);
        if (moon.isPresent()) amount *= moon.get().shardYieldMultiplier();
        int out = (int) Math.floor(amount);
        if (level != null && level.getRandom().nextDouble() < amount - out) out++;
        if (formed && moon.isPresent() && moon.get().crucibleBonusShard()) out++;
        return Math.max(1, out);
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("primed_element", primedElement);
        out.putInt("charges", charges);
        out.putString("held_item", heldItemId == null ? "" : heldItemId.toString());
        out.putInt("held_count", heldItemCount);
        out.putString("held_reaction", heldReactionId == null ? "" : heldReactionId.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        primedElement = in.getStringOr("primed_element", "");
        charges = in.getIntOr("charges", 0);
        String itemStr = in.getStringOr("held_item", "");
        heldItemId = itemStr.isEmpty() ? null : Identifier.parse(itemStr);
        heldItemCount = in.getIntOr("held_count", 0);
        String reactStr = in.getStringOr("held_reaction", "");
        heldReactionId = reactStr.isEmpty() ? null : Identifier.parse(reactStr);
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
