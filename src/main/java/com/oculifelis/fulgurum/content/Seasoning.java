package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Seasoning Cellar rules (week 15). A food counts as seasonable when it carries a food component or sits in
 * {@code #fulgurum:seasonable_foods}, and is not in {@code #fulgurum:unseasonable_foods}. The Salt Mill and Spice Rack
 * read their numbers from the {@code salt_mill} rule.
 */
public final class Seasoning {
    private Seasoning() {}

    public static final TagKey<Item> SEASONABLE = TagKey.create(Registries.ITEM, Fulgurum.id("seasonable_foods"));
    public static final TagKey<Item> UNSEASONABLE = TagKey.create(Registries.ITEM, Fulgurum.id("unseasonable_foods"));

    public static boolean seasonable(ItemStack stack) {
        if (stack.isEmpty() || stack.is(UNSEASONABLE)) return false;
        if (!stack.has(DataComponents.FOOD) && !stack.is(SEASONABLE)) return false;
        return allowReseasoning() || !stack.has(FulgurumComponents.SEASONING.get());
    }

    public static boolean isSalt(ItemStack stack) {
        return stack.is(FulgurumItems.REACTION_SALT.get()) && FulgurumItems.reactionId(stack) != null;
    }

    public static ItemStack season(ItemStack food, Identifier reaction, int count) {
        ItemStack out = food.copyWithCount(count);
        out.set(FulgurumComponents.SEASONING.get(), reaction);
        return out;
    }

    public static int mealsPerSalt() {
        return Math.max(1, Rules.SALT_MILL.i("meals_per_salt", 4));
    }

    public static int maxPerClick() {
        return Math.max(1, Rules.SALT_MILL.i("max_meals_per_click", 8));
    }

    public static boolean allowReseasoning() {
        return Rules.SALT_MILL.b("allow_reseasoning", false);
    }

    public static int linkRadius() {
        return Math.max(0, Rules.SALT_MILL.i("spice_rack_link_radius", 2));
    }

    public static TagKey<Item> rackSalts() {
        Identifier id = Identifier.tryParse(Rules.SALT_MILL.s("rack_allowed_salts_tag", "fulgurum:spice_rack_salts"));
        return TagKey.create(Registries.ITEM, id == null ? Fulgurum.id("spice_rack_salts") : id);
    }
}
