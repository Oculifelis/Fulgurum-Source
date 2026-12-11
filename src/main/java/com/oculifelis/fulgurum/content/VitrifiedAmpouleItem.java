package com.oculifelis.fulgurum.content;

import com.fundamentum.thrown.ThrownWeapons;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.entity.AmpouleEntity;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A thrown Vitrified Ampoule (week 07). It carries a {@code reaction_id} from the Reaction Salt it was filled with and
 * splashes that reaction's first element as an aura, with no damage of its own. Numbers live in the ampoule_rules table.
 */
public class VitrifiedAmpouleItem extends Item {
    public VitrifiedAmpouleItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand).copy();
        InteractionResult result = ThrownWeapons.throwFrom(level, player, hand,
            (lvl, stack) -> new AmpouleEntity(FulgurumEntities.AMPOULE.get(), lvl));
        int cooldown = Rules.AMPOULE_RULES.i("throw_cooldown_ticks", 25);
        if (!level.isClientSide() && cooldown > 0) player.getCooldowns().addCooldown(held, cooldown);
        return result;
    }

    /** The ampoule table entry for the element this stack primes with, or null. */
    public static AmpouleEntry element(ItemStack stack) {
        ReactionEntry reaction = FulgurumTables.reaction(stack.get(FulgurumComponents.REACTION_ID.get()));
        if (reaction == null || reaction.basinInputs().isEmpty()) return null;
        String first = reaction.basinInputs().get(0);
        for (AmpouleEntry entry : FulgurumTables.allAmpoules()) {
            if (first.equals(entry.element())) return entry;
        }
        return null;
    }

    @Override
    public Component getName(ItemStack stack) {
        AmpouleEntry entry = element(stack);
        if (entry == null) return super.getName(stack);
        return Component.translatable("item.fulgurum.vitrified_ampoule.named", Component.translatable(entry.nameKey()))
            .withColor(entry.color());
    }
}
