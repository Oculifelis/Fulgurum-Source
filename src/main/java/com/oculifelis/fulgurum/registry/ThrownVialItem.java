package com.oculifelis.fulgurum.registry;

import com.fundamentum.thrown.ThrownWeapons;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.entity.AmpouleEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Elemental Ampoule ({@code ampoule} true, named by element_id) or Reaction Phial (named by reaction_id). Thrown on use. */
public class ThrownVialItem extends Item {
    private final boolean ampoule;

    public ThrownVialItem(Properties props, boolean ampoule) {
        super(props);
        this.ampoule = ampoule;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return ThrownWeapons.throwFrom(level, player, hand,
            (lvl, stack) -> new AmpouleEntity(FulgurumEntities.AMPOULE.get(), lvl));
    }

    @Override
    public Component getName(ItemStack stack) {
        if (this.ampoule) {
            AmpouleEntry entry = FulgurumTables.ampoule(stack.get(FulgurumComponents.ELEMENT_ID.get()));
            if (entry == null) return super.getName(stack);
            return Component.translatable("item.fulgurum.elemental_ampoule.named", Component.translatable(entry.nameKey()))
                .withColor(entry.color());
        }
        Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
        ReactionEntry entry = FulgurumTables.reaction(id);
        if (entry == null) return super.getName(stack);
        return Component.translatable("item.fulgurum.reaction_phial.named", Component.translatable(entry.nameKey()))
            .withColor(entry.primaryColor());
    }
}
