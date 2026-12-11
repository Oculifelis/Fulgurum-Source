package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.element.ElementAffinities;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementRef;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads what the Assaying Glass shows: auras, affinities and Fundamentum creature types. */
public final class Assay {
    private static final String CREATURE_PREFIX = "creature/";

    private Assay() {}

    /** Whether the player can see assay data: an Assaying Glass in either hand, or a Refraction Monocle worn. */
    public static boolean holdsGlass(Player player) {
        return player != null && (player.getMainHandItem().is(FulgurumItems.ASSAYING_GLASS.get())
            || player.getOffhandItem().is(FulgurumItems.ASSAYING_GLASS.get())
            || wearsMonocle(player)
            || com.oculifelis.fulgurum.content.AssayingMonocles.hasMonocleEquipped(player));
    }

    public static boolean wearsMonocle(LivingEntity entity) {
        return com.fundamentum.curios.Slots.equipped(entity, "head").is(FulgurumItems.REFRACTION_MONOCLE.get());
    }

    /** Aura refs with stack counts, e.g. "#fundamentum:element/fire|2". */
    public static List<String> auras(LivingEntity entity) {
        List<String> out = new ArrayList<>();
        for (ElementAuras.Aura aura : ElementAuras.get(entity)) {
            out.add(aura.element().toString() + "|" + aura.stacks());
        }
        return out;
    }

    /** Resistances and immunities, e.g. "#fundamentum:element/fire|0.5" or "#fundamentum:element/ice|immune". */
    public static List<String> affinities(LivingEntity entity) {
        List<String> out = new ArrayList<>();
        for (ElementAffinities.Affinity affinity : ElementAffinities.of(entity)) {
            for (Map.Entry<ElementRef, Float> e : affinity.resist().entrySet()) {
                out.add(e.getKey().toString() + "|" + e.getValue());
            }
            for (ElementRef ref : affinity.immune()) {
                out.add(ref.toString() + "|immune");
            }
        }
        return out;
    }

    /** Every {@code #fundamentum:creature/<type>} tag on the entity's type, as the bare type name. */
    public static List<String> creatureTypes(Entity entity) {
        List<String> out = new ArrayList<>();
        BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(entity.getType()).tags().forEach(tag -> {
            if ("fundamentum".equals(tag.location().getNamespace()) && tag.location().getPath().startsWith(CREATURE_PREFIX)) {
                out.add(tag.location().getPath().substring(CREATURE_PREFIX.length()));
            }
        });
        out.sort(String::compareTo);
        return out;
    }

    /** Readable element name for a ref string, falling back to the path. */
    public static String elementLabel(String ref) {
        try {
            return ElementRef.parse(ref).name().getString();
        } catch (RuntimeException e) {
            int slash = ref.lastIndexOf('/');
            return slash >= 0 ? ref.substring(slash + 1) : ref;
        }
    }
}
