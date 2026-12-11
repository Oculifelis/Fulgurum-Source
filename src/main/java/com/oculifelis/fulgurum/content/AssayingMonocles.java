package com.oculifelis.fulgurum.content;

import com.fundamentum.curios.Slots;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.mechanic.Assay;
import com.oculifelis.fulgurum.registry.FulgurumAdditions;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Assaying Monocle: worn in the head slot, it reads the creature under the crosshair. The server checks range, line of
 * sight and invisibility every few ticks and keeps the result on the wearer (synced only to that player): the target's
 * id and its affinities. The client draws aura pips (auras are already synced by Fundamentum) and affinity chevrons
 * beside the crosshair. Jade also shows the full assay while it is worn.
 */
public final class AssayingMonocles {
    /** What the wearer is looking at: the entity id (-1 for nothing) and its affinities as "ref|value" strings. */
    public record Sight(int entity, List<String> affinities) {
        public static final Sight NONE = new Sight(-1, List.of());
        public static final StreamCodec<io.netty.buffer.ByteBuf, Sight> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Sight::entity,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Sight::affinities,
            Sight::new);
    }

    public static final Supplier<AttachmentType<Sight>> SIGHT = FulgurumAdditions.ATTACHMENTS.register("monocle_sight",
        () -> AttachmentType.builder(() -> Sight.NONE).sync((holder, to) -> holder == to, Sight.STREAM_CODEC).build());

    private AssayingMonocles() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(AssayingMonocles::tick);
    }

    public static boolean hasMonocleEquipped(LivingEntity entity) {
        return entity != null && Slots.equipped(entity, "head").is(FulgurumContent.ASSAYING_MONOCLE.get());
    }

    public static double maxDistance() {
        return Math.max(1.0, Rules.MONOCLE_DISPLAY.d("max_inspect_distance", 16.0));
    }

    /** Range, line of sight and invisibility checks, so the monocle never finds what the wearer cannot see. */
    public static boolean canInspect(Player player, @Nullable LivingEntity target) {
        if (player == null || target == null || target == player || !target.isAlive() || target.isSpectator()) return false;
        if (Rules.MONOCLE_DISPLAY.b("hide_on_invisible_targets", true) && (target.isInvisible()
            || target.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY))) return false;
        if (player.distanceTo(target) > maxDistance()) return false;
        return !Rules.MONOCLE_DISPLAY.b("require_line_of_sight", true) || player.hasLineOfSight(target);
    }

    /** The living creature under the player's crosshair within inspect range, ignoring blocks (line of sight is checked after). */
    public static @Nullable LivingEntity lookTarget(Player player) {
        double max = maxDistance();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F).scale(max);
        AABB box = player.getBoundingBox().expandTowards(look).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(look), box,
            e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), max * max);
        Entity e = hit == null ? null : hit.getEntity();
        return e instanceof LivingEntity living ? living : null;
    }

    public static Sight sightOf(Player player, @Nullable LivingEntity target) {
        if (!canInspect(player, target)) return Sight.NONE;
        List<String> aff = Rules.MONOCLE_DISPLAY.b("show_affinity_chevrons", true) ? Assay.affinities(target) : List.of();
        return new Sight(target.getId(), List.copyOf(aff));
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int interval = Math.max(1, Rules.MONOCLE_DISPLAY.i("update_interval_ticks", 5));
        if ((player.tickCount + player.getId()) % interval != 0) return;
        Sight now = hasMonocleEquipped(player) ? sightOf(player, lookTarget(player)) : Sight.NONE;
        if (!now.equals(player.getData(SIGHT))) player.setData(SIGHT, now);
    }
}
