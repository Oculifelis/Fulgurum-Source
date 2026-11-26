package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.element.ElementAffinities;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.glow.Glows;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

public final class AssayingHandler {
    private AssayingHandler() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(AssayingHandler::onEntityInteract);
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(event.getHand());
        if (!held.is(FulgurumItems.ASSAYING_GLASS.get())) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;

        if (!player.level().isClientSide()) {
            List<ElementAuras.Aura> auras = ElementAuras.get(target);
            List<ElementAffinities.Affinity> affinities = ElementAffinities.of(target);
            List<String> types = Assay.creatureTypes(target);

            int glowColor = 0x7FD4FF;
            StringBuilder auraText = new StringBuilder();
            for (ElementAuras.Aura aura : auras) {
                if (!auraText.isEmpty()) auraText.append(", ");
                auraText.append(aura.element().id().getPath()).append(" x").append(aura.stacks());
                if (aura.element().element() != null) {
                    glowColor = aura.element().element().color();
                }
            }
            if (auraText.isEmpty()) auraText.append("none");

            int affCount = 0;
            for (ElementAffinities.Affinity a : affinities) {
                affCount += a.resist().size() + a.immune().size();
            }

            Glows.apply(target, glowColor, 100);
            String typeLabel = types.isEmpty() ? "standard" : String.join(",", types);
            player.sendOverlayMessage(Component.translatable(
                "message.fulgurum.assay_report",
                target.getDisplayName(),
                auraText.toString(),
                typeLabel,
                affCount
            ));
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
