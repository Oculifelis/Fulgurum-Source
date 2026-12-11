package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** An arrow attuned to a reaction. It flies in the reaction's colour and sets off both of its elements on a mob it hits. */
public class ReactionArrowItem extends ArrowItem {
    public ReactionArrowItem(Properties props) {
        super(props);
    }

    /** Colours the arrow's flight like a tipped arrow, without giving it any effect. */
    public static void tint(ItemStack stack) {
        Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
        ReactionEntry entry = FulgurumTables.reaction(id);
        if (entry == null) return;
        stack.set(DataComponents.POTION_CONTENTS,
            new PotionContents(Optional.empty(), Optional.of(entry.primaryColor()), List.<MobEffectInstance>of(), Optional.empty()));
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity owner, ItemStack weapon) {
        ItemStack shot = ammo.copyWithCount(1);
        tint(shot);
        return new Arrow(level, owner, shot, weapon);
    }

    @Override
    public Component getName(ItemStack stack) {
        ReactionEntry entry = FulgurumTables.reaction(stack.get(FulgurumComponents.REACTION_ID.get()));
        if (entry == null) return super.getName(stack);
        return Component.translatable("item.fulgurum.reaction_arrow.named", Component.translatable(entry.nameKey()))
            .withColor(entry.primaryColor());
    }
}
