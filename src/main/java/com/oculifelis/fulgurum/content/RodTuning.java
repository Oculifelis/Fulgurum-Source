package com.oculifelis.fulgurum.content;

import com.fundamentum.damage.Elements;
import com.fundamentum.element.ElementRef;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.oculifelis.fulgurum.api.ArcForkPulseEvent;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Arc Fork and tuned Fulgurite Rod rules (week 12). A rod tuned to an element adds a Pure-grade weight bonus to catches
 * whose reaction involves that element and spends one of its charges on each. A rod tuned from an element-tuned
 * Campanile bell also sends out a Discord pulse on matching catches when Campanile is installed. Nothing here links
 * against Campanile: the bell's tuning and the Discord effect are looked up by id.
 */
public final class RodTuning {
    private RodTuning() {}

    private static final Identifier BELL_TUNING = Identifier.fromNamespaceAndPath("campanile", "tuning");
    private static final Identifier DISCORD = Identifier.fromNamespaceAndPath("campanile", "discord");
    private static final Map<UUID, Long> LAST_PULSE = new HashMap<>();

    public static int chargesPerTune() {
        return Math.max(1, Rules.ROD_TUNING.i("charges_per_tune", 50));
    }

    public static double pureBonus() {
        return Math.max(0.0, Rules.ROD_TUNING.d("matching_pure_weight_bonus", 0.15));
    }

    public static double pulseRadius() {
        return Math.max(0.0, Math.min(32.0, Rules.ROD_TUNING.d("campanile_discord_radius", 6.0)));
    }

    public static int pulseTicks() {
        return Math.max(1, Rules.ROD_TUNING.i("campanile_discord_ticks", 80));
    }

    public static int pulseCooldown() {
        return Math.max(0, Rules.ROD_TUNING.i("campanile_pulse_cooldown_ticks", 60));
    }

    /** The elements a reaction is made of, read from its basin inputs. */
    public static List<Elements.Element> elementsOf(@Nullable Identifier reactionId) {
        List<Elements.Element> out = new ArrayList<>();
        ReactionEntry entry = reactionId == null ? null : FulgurumTables.reaction(reactionId);
        if (entry == null) return out;
        for (String s : entry.basinInputs()) {
            try {
                ElementRef ref = ElementRef.parse(s);
                Elements.Element e = ref.tag() ? ref.element() : null;
                if (e != null && !out.contains(e)) out.add(e);
            } catch (RuntimeException ignored) {
                // a bad element id in a pack's reaction file adds nothing
            }
        }
        return out;
    }

    /** True when the reaction involves {@code element} or one of its variants. */
    public static boolean matches(Identifier element, @Nullable Identifier reactionId) {
        Elements.Element tuned = Elements.get(element);
        if (tuned == null) return false;
        for (Elements.Element e : elementsOf(reactionId)) {
            if (e.isA(tuned) || tuned.isA(e)) return true;
        }
        return false;
    }

    /**
     * The next element a fork takes from a reaction: its first element, or the next one when the fork already holds
     * one of them, so using the same shard again steps through the reaction's elements.
     */
    public static @Nullable Identifier nextElement(@Nullable ArcTune current, @Nullable Identifier reactionId) {
        List<Elements.Element> list = elementsOf(reactionId);
        if (list.isEmpty()) return null;
        if (current != null) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).id().equals(current.element())) return list.get((i + 1) % list.size()).id();
            }
        }
        return list.get(0).id();
    }

    /** Tunes a rod from a tuned fork: full charges, the fork's element and resonance. False when the fork is blank. */
    public static boolean tuneRod(ItemStack fork, ItemStack rod) {
        ArcTune tune = fork.get(FulgurumComponents.ARC_TUNE.get());
        if (tune == null) return false;
        rod.set(FulgurumComponents.ARC_TUNE.get(), new ArcTune(tune.element(), chargesPerTune(), tune.resonance()));
        return true;
    }

    /**
     * The element of an element-tuned Campanile bell, or null. Reads the bell's {@code campanile:tuning} component by
     * id, takes its root tuning and looks for an {@code element} field in that tuning's data file.
     */
    @SuppressWarnings("unchecked")
    public static @Nullable Identifier bellElement(ItemStack bell, @Nullable MinecraftServer server) {
        if (server == null) return null;
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(BELL_TUNING);
        if (type == null) return null;
        Object value = bell.get(type);
        Codec<Object> codec = (Codec<Object>) type.codec();
        if (value == null || codec == null) return null;
        Optional<JsonElement> json = codec.encodeStart(JsonOps.INSTANCE, value).result();
        if (json.isEmpty() || !json.get().isJsonObject()) return null;
        JsonElement voices = json.get().getAsJsonObject().get("voices");
        if (voices == null || !voices.isJsonArray() || voices.getAsJsonArray().isEmpty()) return null;
        Identifier root = Identifier.tryParse(voices.getAsJsonArray().get(0).getAsString());
        if (root == null) return null;
        Identifier file = Identifier.fromNamespaceAndPath(root.getNamespace(), "campanile/tunings/" + root.getPath() + ".json");
        try (Reader reader = server.getResourceManager().openAsReader(file)) {
            JsonObject o = JsonParser.parseReader(reader).getAsJsonObject();
            Identifier element = Identifier.tryParse(Rules.s(o, "element", ""));
            return element != null && Elements.get(element) != null ? element : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * A rod catch: when the held rod is tuned to an element in this reaction, spends a charge, sends the Campanile
     * pulse if the rod has resonance, and returns the extra Pure weight for the grade roll. 0 for any other catch.
     */
    public static double onCatch(ServerPlayer player, ItemStack rod, Identifier reactionId, LivingEntity target) {
        ArcTune tune = rod.get(FulgurumComponents.ARC_TUNE.get());
        if (tune == null || tune.charges() <= 0 || !matches(tune.element(), reactionId)) return 0.0;
        int left = tune.charges() - 1;
        if (left <= 0) rod.remove(FulgurumComponents.ARC_TUNE.get());
        else rod.set(FulgurumComponents.ARC_TUNE.get(), tune.withCharges(left));
        if (tune.resonance() && target.level() instanceof ServerLevel server) pulse(server, player, target.position(), tune.element());
        return pureBonus();
    }

    /** True and stamps the time when this player's pulse is off cooldown; one cooldown per player across every rod. */
    public static boolean claimPulse(ServerPlayer player, long now) {
        Long last = LAST_PULSE.get(player.getUUID());
        if (last != null && now - last < pulseCooldown()) return false;
        LAST_PULSE.put(player.getUUID(), now);
        return true;
    }

    /** The Discord pulse around a matching catch; the number of hostile mobs it reached, or -1 while cooling down. */
    public static int pulse(ServerLevel level, ServerPlayer player, Vec3 center, Identifier element) {
        Optional<Holder.Reference<MobEffect>> discord = BuiltInRegistries.MOB_EFFECT.get(DISCORD);
        if (discord.isEmpty()) return 0;
        if (!claimPulse(player, level.getGameTime())) return -1;
        double r = pulseRadius();
        int hit = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(r),
            m -> m.isAlive() && m instanceof Enemy && m.distanceToSqr(center) <= r * r)) {
            mob.addEffect(new MobEffectInstance(discord.get(), pulseTicks()), player);
            hit++;
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1.0, center.z, 24, r * 0.3, 0.4, r * 0.3, 0.1);
        NeoForge.EVENT_BUS.post(new ArcForkPulseEvent(player, center, element, hit));
        FulgurumLinks.arcForkPulse(level, player, center, element, hit);
        return hit;
    }
}
