package com.oculifelis.fulgurum.world;

import com.fundamentum.food.Food;
import com.fundamentum.port.FId;
import com.fundamentum.unlock.Unlocks;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.BasinReagent;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Optional;

public final class BlockInteractionHandler {
    private BlockInteractionHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BlockInteractionHandler::onRightClickBlock);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return;

        if (held.is(com.oculifelis.fulgurum.content.FulgurumContent.CRYSTAL_LOUPE.get())) {
            if (level.isClientSide() || com.oculifelis.fulgurum.content.CrystalLoupeItem.inspect(be, player)) {
                cancelSuccess(event);
            }
            return;
        }

        if (be instanceof CatcherSpireBlockEntity spire) {
            var bellRule = com.oculifelis.fulgurum.mechanic.ResonanceEcho.bellFor(player, held);
            if (bellRule.isPresent()) {
                if (level instanceof net.minecraft.server.level.ServerLevel server) {
                    com.oculifelis.fulgurum.mechanic.ResonanceEcho.ring(server, pos, player, held, bellRule.get(), spire);
                }
                cancelSuccess(event);
                return;
            }
            if (!level.isClientSide()) {
                java.util.List<ItemStack> extracted = spire.extractAll();
                if (!extracted.isEmpty()) {
                    for (ItemStack s : extracted) giveOrDrop(player, s);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
                } else {
                    player.sendOverlayMessage(Component.translatable("message.fulgurum.spire_empty"));
                }
            }
            cancelSuccess(event);
            return;
        }

        if (held.is(com.oculifelis.fulgurum.content.FulgurumContent.ARC_FORK.get())) {
            Identifier forkReaction = be instanceof WardingCairnBlockEntity c ? c.reactionId()
                : be instanceof ReactionBasinBlockEntity b && b.hasHeldItem() ? FulgurumItems.reactionId(b.heldItem()) : null;
            if (com.oculifelis.fulgurum.content.ArcForkItem.useOnReaction(level, player, held, forkReaction)) {
                cancelSuccess(event);
                return;
            }
        }

        if (be instanceof ReactionBasinBlockEntity basin) {
            if (handleBasin(level, pos, player, held, basin)) {
                cancelSuccess(event);
            }
            return;
        }

        if (be instanceof WardingCairnBlockEntity cairn) {
            if (handleCairn(level, pos, player, held, cairn, event.getFace())) {
                cancelSuccess(event);
            }
            return;
        }

        if (be instanceof ReactionAccentBlockEntity accent) {
            if (held.is(FulgurumItems.REACTION_SHARD.get()) || held.is(FulgurumItems.REACTION_SALT.get())) {
                Identifier id = FulgurumItems.reactionId(held);
                if (id != null) {
                    if (!level.isClientSide()) {
                        accent.setReaction(id);
                        if (held.is(FulgurumItems.REACTION_SALT.get())) {
                            held.consume(1, player);
                        }
                        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.7F, 1.3F);
                        player.sendOverlayMessage(Component.translatable("message.fulgurum.accent_tinted", id.getPath()));
                    }
                    cancelSuccess(event);
                }
            }
        }
    }

    private static boolean handleBasin(Level level, BlockPos pos, Player player, ItemStack held, ReactionBasinBlockEntity basin) {
        // Discharge with Fulgurite Rod while sneaking
        if (held.is(FulgurumItems.FULGURITE_ROD.get()) && player.isShiftKeyDown()) {
            // An empty, unprimed basin: show or hide the Vitreous Crucible frame guide instead
            if (!basin.hasHeldItem() && basin.primedElement().isBlank()) {
                if (player instanceof ServerPlayer sp) toggleCruciblePreview(sp, pos);
                return true;
            }
            if (!level.isClientSide()) {
                basin.clearPrime();
                ItemStack item = basin.takeHeldItem();
                if (!item.isEmpty()) giveOrDrop(player, item);
                player.sendOverlayMessage(Component.translatable("message.fulgurum.basin_cleared"));
            }
            return true;
        }

        // Season food using Reaction Salt placed inside the basin
        if (basin.hasHeldItem() && basin.heldItem().is(FulgurumItems.REACTION_SALT.get()) && Food.edible(player, held)) {
            Identifier saltId = FulgurumItems.reactionId(basin.heldItem());
            if (saltId != null) {
                if (!level.isClientSide()) {
                    ItemStack seasoned = held.copyWithCount(1);
                    seasoned.set(FulgurumComponents.SEASONING.get(), saltId);
                    held.consume(1, player);
                    basin.takeHeldItem();
                    giveOrDrop(player, seasoned);
                    level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 1.3F);
                    player.sendOverlayMessage(Component.translatable("message.fulgurum.food_seasoned", saltId.getPath()));
                }
                return true;
            }
        }

        // Empty hand extracts held item
        if (held.isEmpty() && basin.hasHeldItem()) {
            if (!level.isClientSide()) {
                giveOrDrop(player, basin.takeHeldItem());
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return true;
        }

        // Reagent primes or reacts the basin
        Optional<BasinReagent> reagentOpt = FulgurumTables.findReagent(held, level.registryAccess());
        if (reagentOpt.isPresent()) {
            BasinReagent reagent = reagentOpt.get();
            if (!level.isClientSide()) {
                ItemStack result = basin.introduceElement(reagent.element());
                held.consume(1, player);
                ItemStack remainder = reagent.remainderStack();
                if (!remainder.isEmpty() && !player.hasInfiniteMaterials()) giveOrDrop(player, remainder);
                if (!result.isEmpty()) {
                    giveOrDrop(player, result);
                    Identifier outReaction = FulgurumItems.reactionId(result);
                    if (outReaction != null && player instanceof ServerPlayer sp) {
                        Unlocks.grant(sp, FId.of(Fulgurum.MODID, "reaction/" + outReaction.getPath()));
                    }
                    level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.9F, 1.1F);
                } else {
                    if (reagent.charges() > 1 && basin.primedElement().equals(reagent.element())) {
                        basin.prime(reagent.element(), reagent.charges() - 1);
                    }
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
                    player.sendOverlayMessage(Component.translatable("message.fulgurum.basin_primed", basin.primedElement(), basin.charges()));
                }
            }
            return true;
        }

        // Non-reagent item sits inside basin for transmutation or salt seasoning
        if (basin.canAccept(held)) {
            if (!level.isClientSide()) {
                if (basin.placeHeldItem(held)) {
                    held.consume(1, player);
                    level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                }
            }
            return true;
        }
        return false;
    }

    private static boolean handleCairn(Level level, BlockPos pos, Player player, ItemStack held, WardingCairnBlockEntity cairn,
                                       net.minecraft.core.Direction face) {
        var lens = com.oculifelis.fulgurum.content.CairnLenses.forStack(held);
        if (lens != null) {
            if (!level.isClientSide()) {
                ItemStack prev = cairn.mountLens(held.copyWithCount(1), face);
                held.consume(1, player);
                if (!prev.isEmpty()) giveOrDrop(player, prev);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
                if (level instanceof net.minecraft.server.level.ServerLevel server && !cairn.hidesParticles()) {
                    com.oculifelis.fulgurum.content.CairnLenses.outline(server, pos, cairn.lensFace(), lens, cairn.effectiveRadius());
                }
            }
            return true;
        }
        if (held.isEmpty() && player.isShiftKeyDown() && cairn.hasLens()) {
            if (!level.isClientSide()) {
                giveOrDrop(player, cairn.removeLens());
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return true;
        }
        if (held.is(FulgurumItems.REACTION_SHARD.get()) || held.is(FulgurumItems.TEMPERED_CORE.get())) {
            Identifier id = FulgurumItems.reactionId(held);
            if (id == null) return false;
            if (!level.isClientSide()) {
                boolean tempered = held.is(FulgurumItems.TEMPERED_CORE.get());
                ItemStack prev = cairn.socketCrystal(id, tempered, com.oculifelis.fulgurum.api.ShardGradeHelper.getGrade(held));
                cairn.setPhase(com.oculifelis.fulgurum.content.PhaseSteeping.phase(held));
                held.consume(1, player);
                if (!prev.isEmpty()) giveOrDrop(player, prev);
                level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.8F, 1.2F);
                player.sendOverlayMessage(Component.translatable("message.fulgurum.cairn_socketed", id.getPath()));
            }
            return true;
        }
        if (held.isEmpty() && cairn.reactionId() != null) {
            if (!level.isClientSide()) {
                giveOrDrop(player, cairn.removeCrystal());
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.9F);
            }
            return true;
        }
        return false;
    }

    private static final java.util.Set<java.util.UUID> CRUCIBLE_PREVIEWS = new java.util.HashSet<>();

    private static void toggleCruciblePreview(ServerPlayer player, BlockPos pos) {
        if (CRUCIBLE_PREVIEWS.remove(player.getUUID())) {
            com.fundamentum.multiblock.Multiblocks.clearPreview(player);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.crucible_preview_cleared"));
            return;
        }
        CRUCIBLE_PREVIEWS.add(player.getUUID());
        com.fundamentum.multiblock.Multiblocks.preview(player, ReactionBasinBlockEntity.CRUCIBLE, pos, player.getDirection(), false);
        player.sendOverlayMessage(Component.translatable("message.fulgurum.crucible_preview"));
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void cancelSuccess(PlayerInteractEvent.RightClickBlock event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
