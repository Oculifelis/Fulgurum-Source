package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.attribute.StatAttributes;
import com.fundamentum.food.Food;
import com.fundamentum.food.FoodGroups;
import com.fundamentum.food.FoodValues;
import com.fundamentum.port.FId;
import com.fundamentum.port.FVanilla;
import com.fundamentum.sickness.Sickness;
import com.fundamentum.slots.Slots;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumEffects;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Optional;

public final class SeasonedFoodHandler {
    private static final int BASE_SALT_SICKNESS_TICKS = 600;

    private SeasonedFoodHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SeasonedFoodHandler::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(SeasonedFoodHandler::onUseStart);
        Food.modify(SeasonedFoodHandler::modifySeasonedFood);
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!player.isShiftKeyDown()) return;
        InteractionHand hand = event.getHand();
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack foodStack = player.getItemInHand(hand);
        ItemStack saltStack = player.getItemInHand(otherHand);

        if (!saltStack.is(FulgurumItems.REACTION_SALT.get())) return;
        if (!Food.edible(player, foodStack)) return;

        Identifier saltId = FulgurumItems.reactionId(saltStack);
        if (saltId == null) return;

        Level level = player.level();
        if (!level.isClientSide()) {
            ItemStack seasoned = foodStack.copyWithCount(1);
            seasoned.set(FulgurumComponents.SEASONING.get(), saltId);
            foodStack.consume(1, player);
            saltStack.consume(1, player);
            if (!player.getInventory().add(seasoned)) {
                player.drop(seasoned, false);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.5F, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.food_seasoned", saltId.getPath()));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static void onUseStart(LivingEntityUseItemEvent.Start event) {
        ItemStack stack = event.getItem();
        if (!stack.has(FulgurumComponents.SEASONING.get())) return;
        if (event.getEntity().hasEffect(FulgurumEffects.SALT_SICKNESS)) {
            event.setCanceled(true);
            if (event.getEntity() instanceof Player p && !p.level().isClientSide()) {
                p.sendOverlayMessage(Component.translatable("message.fulgurum.salt_sickness_blocked"));
            }
        }
    }

    private static FoodValues modifySeasonedFood(ServerPlayer player, ItemStack stack, FoodValues base) {
        Identifier reactionId = stack.get(FulgurumComponents.SEASONING.get());
        if (reactionId == null) return base;

        ReactionEntry entry = FulgurumTables.reaction(reactionId);
        if (entry == null) return base;

        ReactionEntry.SaltRule rule = entry.salt();
        boolean hasCharm = Slots.firstMatching(player, s -> s.is(FulgurumItems.TASTERS_CHARM.get())).isPresent();
        FId preferredGroup = FId.tryOf(rule.preferredFoodGroup());
        boolean matchedGroup = preferredGroup != null && FoodGroups.in(stack, preferredGroup);

        int duration = rule.duration();
        int amplifier = rule.amplifier();
        if (matchedGroup) {
            double mult = hasCharm ? rule.matchedDurationMultiplier() + 0.35 : rule.matchedDurationMultiplier();
            duration = (int) Math.round(duration * mult);
            amplifier += rule.matchedAmplifierBonus();
        } else if (hasCharm) {
            duration = (int) Math.round(duration * 1.2);
        }

        // Apply Reaction Salt sickness paced by Fundamentum's sickness_duration attribute
        double sicknessScale = FVanilla.attributeValue(player, StatAttributes.SICKNESS_DURATION);
        if (sicknessScale <= 0.0) sicknessScale = 1.0;
        if (hasCharm) sicknessScale *= 0.65;
        int sicknessTicks = Math.max(40, (int) Math.round(BASE_SALT_SICKNESS_TICKS * sicknessScale));
        FVanilla.addEffect(player, FulgurumEffects.SALT_SICKNESS, sicknessTicks, 0);
        Sickness.trigger(player, stack);

        Optional<Holder.Reference<MobEffect>> effectOpt = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(rule.effectId()));
        if (effectOpt.isPresent()) {
            MobEffectInstance inst = new MobEffectInstance(effectOpt.get(), duration, amplifier);
            return base.withEffect(inst, 1.0F);
        }
        return base;
    }
}
