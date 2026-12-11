package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.Fulgurum;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FulgurumRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Fulgurum.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<KeepReactionRecipe>> SHAPELESS_KEEP_REACTION =
        SERIALIZERS.register("shapeless_keep_reaction", () -> KeepReactionRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TuneRodRecipe>> TUNE_ROD =
        SERIALIZERS.register("tune_rod", () -> TuneRodRecipe.SERIALIZER);

    private FulgurumRecipes() {}

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }
}
