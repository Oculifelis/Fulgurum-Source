package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementRef;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.ResonanceRule;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * A resonance bell used while sneaking on a stocked Catcher Spire echoes the stored shard's first element as an aura
 * on every non-player mob in range. No shard is spent; the bell goes on cooldown.
 */
public final class ResonanceEcho {
    private ResonanceEcho() {}

    /** The rule that makes {@code held} a bell for a sneaking {@code player}, if any. */
    public static Optional<ResonanceRule> bellFor(Player player, ItemStack held) {
        if (!player.isShiftKeyDown()) return Optional.empty();
        return FulgurumTables.resonanceBell(held);
    }

    /** Runs the echo and returns how many mobs took the aura, or -1 when nothing rang (cooldown, empty spire). */
    public static int ring(ServerLevel level, BlockPos pos, Player player, ItemStack bell, ResonanceRule rule,
                           CatcherSpireBlockEntity spire) {
        if (player.getCooldowns().isOnCooldown(bell)) return -1;
        if (spire.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.fulgurum.spire_empty"));
            return -1;
        }
        ReactionEntry entry = FulgurumTables.reaction(spire.storedReaction());
        if (entry == null || entry.basinInputs().isEmpty()) return -1;
        ElementRef element = ElementRef.parse(entry.basinInputs().get(0));
        int ticks = rule.echoAuraSeconds() * 20;
        ElementAuras.AuraDef def = new ElementAuras.AuraDef(Optional.of(element), 1.0F, ticks, 0.0F, 1, 0.0F);

        double r = rule.echoRadius();
        Vec3 center = Vec3.atCenterOf(pos);
        List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(r),
            e -> e.isAlive() && !(e instanceof Player) && e.distanceToSqr(center) <= r * r);
        for (LivingEntity mob : mobs) {
            ElementAuras.apply(mob, element, def, null);
        }

        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        int points = Math.max(16, (int) (r * 6));
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2 * i) / points;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                center.x + Math.cos(a) * r, pos.getY() + 0.6, center.z + Math.sin(a) * r, 1, 0.0, 0.05, 0.0, 0.0);
        }
        level.sendParticles(ParticleTypes.END_ROD, center.x, pos.getY() + 1.1, center.z, 6, 0.15, 0.3, 0.15, 0.01);

        if (rule.echoCooldownTicks() > 0) player.getCooldowns().addCooldown(bell, rule.echoCooldownTicks());
        if (rule.echoDurabilityCost() > 0 && bell.isDamageableItem()) {
            bell.hurtAndBreak(rule.echoDurabilityCost(), player, EquipmentSlot.MAINHAND);
        }
        player.sendOverlayMessage(Component.translatable("message.fulgurum.spire_echo", mobs.size()));
        return mobs.size();
    }
}
