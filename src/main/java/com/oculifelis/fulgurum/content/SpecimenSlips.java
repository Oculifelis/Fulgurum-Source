package com.oculifelis.fulgurum.content;

import com.fundamentum.guide.book.GuideBooks;
import com.fundamentum.port.FId;
import com.fundamentum.unlock.Unlocks;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.api.SpecimenSlipEvent;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Fieldbook Press and Specimen Slips (week 13). A player's Fieldbook record is the set of reaction unlocks
 * ({@code fulgurum:reaction/<name>}) they hold; the press copies part of it onto a slip and a slip copies it back.
 */
public final class SpecimenSlips {
    private static final FId FIELDBOOK = FId.of(Fulgurum.MODID, "fieldbook");

    private SpecimenSlips() {}

    public static int maxPerSlip() {
        return Math.max(1, Math.min(16, Rules.FIELDBOOK_PRESS.i("max_reactions_per_slip", 4)));
    }

    public static int inkPerSac() {
        return Math.max(1, Rules.FIELDBOOK_PRESS.i("ink_uses_per_sac", 8));
    }

    /** Ink charges the press can hold: two sacs' worth. */
    public static int inkCap() {
        return inkPerSac() * 2;
    }

    public static boolean consumeOnStudy() {
        return Rules.FIELDBOOK_PRESS.b("consume_slip_on_study", false);
    }

    public static boolean slipXp() {
        return Rules.FIELDBOOK_PRESS.b("grant_discovery_xp_from_slips", false);
    }

    public static int slipXpPerReaction() {
        return Math.max(0, Rules.FIELDBOOK_PRESS.i("discovery_xp_per_reaction", 2));
    }

    public static TagKey<Item> inksTag() {
        Identifier id = Identifier.tryParse(Rules.FIELDBOOK_PRESS.s("valid_inks_tag", "fulgurum:press_inks"));
        return TagKey.create(Registries.ITEM, id == null ? Fulgurum.id("press_inks") : id);
    }

    /** Ink charges one ink item gives; items in {@code double_inks} give twice as many. */
    public static int inkFrom(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(inksTag())) return 0;
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return Rules.FIELDBOOK_PRESS.list("double_inks").contains(id) ? inkPerSac() * 2 : inkPerSac();
    }

    public static boolean isFieldbook(ItemStack stack) {
        return !stack.isEmpty() && FIELDBOOK.equals(GuideBooks.BOOK.get(stack));
    }

    public static boolean hasFieldbook(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isFieldbook(player.getInventory().getItem(i))) return true;
        }
        return AssayersKits.hasSeatedFieldbook(player);
    }

    public static FId unlockOf(Identifier reaction) {
        return FId.of(Fulgurum.MODID, "reaction/" + reaction.getPath());
    }

    public static boolean knows(ServerPlayer player, Identifier reaction) {
        return Unlocks.has(player, unlockOf(reaction));
    }

    /** Every reaction this player has recorded, in id order. */
    public static List<Identifier> known(ServerPlayer player) {
        List<Identifier> out = new ArrayList<>();
        for (ReactionEntry e : FulgurumTables.allReactions()) {
            if (knows(player, e.reaction())) out.add(e.reaction());
        }
        out.sort(Identifier::compareTo);
        return out;
    }

    public static Component name(Identifier reaction) {
        ReactionEntry e = FulgurumTables.reaction(reaction);
        return e != null && e.nameKey() != null && !e.nameKey().isBlank() ? Component.translatable(e.nameKey())
            : Component.literal(reaction.toString());
    }

    @Nullable
    public static SlipRecord record(ItemStack stack) {
        return stack.get(FulgurumComponents.SLIP_RECORD.get());
    }

    /** A stamped slip recording these reactions. */
    public static ItemStack stamp(ItemStack blank, List<Identifier> reactions, String author) {
        ItemStack out = blank.copyWithCount(1);
        out.set(FulgurumComponents.SLIP_RECORD.get(), new SlipRecord(reactions, author));
        out.set(DataComponents.MAX_STACK_SIZE, 1);
        return out;
    }

    /** Records every reaction the player lacks. Returns how many were new; XP only when the rule allows it. */
    public static int study(ServerPlayer player, Collection<Identifier> reactions) {
        int learned = 0;
        for (Identifier r : reactions) {
            if (FulgurumTables.reaction(r) == null || knows(player, r)) continue;
            if (Unlocks.grant(player, unlockOf(r))) learned++;
        }
        if (learned > 0 && slipXp()) player.giveExperiencePoints(learned * slipXpPerReaction());
        NeoForge.EVENT_BUS.post(new SpecimenSlipEvent.Studied(player, List.copyOf(reactions), learned));
        FulgurumLinks.specimenStudied(player, List.copyOf(reactions), learned);
        return learned;
    }

    /** Sends the study result as an overlay message. */
    public static void report(Player player, int learned) {
        player.sendOverlayMessage(learned > 0 ? Component.translatable("message.fulgurum.slip_learned", learned)
            : Component.translatable("message.fulgurum.slip_known"));
    }
}
