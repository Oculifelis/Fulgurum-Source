package com.oculifelis.fulgurum.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Shapeless crafting that carries the {@code fulgurum:reaction_id} of the first attuned input over to the result.
 * Recipe JSON: {@code {"type":"fulgurum:shapeless_keep_reaction","ingredients":[...],"result":{...}}}.
 */
public class KeepReactionRecipe extends NormalCraftingRecipe {
    public static final MapCodec<KeepReactionRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
        CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo),
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(o -> o.result),
        Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(o -> o.ingredients)
    ).apply(i, KeepReactionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, KeepReactionRecipe> STREAM_CODEC = StreamCodec.composite(
        Recipe.CommonInfo.STREAM_CODEC, o -> o.commonInfo,
        CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> o.bookInfo,
        ItemStackTemplate.STREAM_CODEC, o -> o.result,
        Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), o -> o.ingredients,
        KeepReactionRecipe::new
    );

    public static final RecipeSerializer<KeepReactionRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final ItemStackTemplate result;
    private final List<Ingredient> ingredients;

    public KeepReactionRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ItemStackTemplate result, List<Ingredient> ingredients) {
        super(commonInfo, bookInfo);
        this.result = result;
        this.ingredients = ingredients;
    }

    @Override
    public RecipeSerializer<KeepReactionRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(this.ingredients);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.ingredientCount() != this.ingredients.size()) {
            return false;
        }
        List<ItemStack> present = new ArrayList<>(input.ingredientCount());
        Identifier seen = null;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            present.add(stack);
            Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
            if (id == null) continue;
            // every attuned input must carry the same reaction
            if (seen != null && !seen.equals(id)) return false;
            seen = id;
        }
        return RecipeMatcher.findMatches(present, this.ingredients) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack out = this.result.create();
        for (ItemStack stack : input.items()) {
            Identifier id = stack.isEmpty() ? null : stack.get(FulgurumComponents.REACTION_ID.get());
            if (id != null) {
                out.set(FulgurumComponents.REACTION_ID.get(), id);
                if (out.is(FulgurumItems.REACTION_SALT.get()) && stack.is(FulgurumItems.REACTION_SHARD.get())
                    && com.oculifelis.fulgurum.api.ShardGradeHelper.hasGrade(stack)) {
                    out.setCount(Math.max(1, com.oculifelis.fulgurum.api.ShardGradeHelper.saltYield(
                        com.oculifelis.fulgurum.api.ShardGradeHelper.getGrade(stack))));
                }
                break;
            }
        }
        if (out.getItem() instanceof ReactionArrowItem) ReactionArrowItem.tint(out);
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return CraftingRecipe.defaultCraftingReminder(input);
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new ShapelessCraftingRecipeDisplay(
            this.ingredients.stream().map(Ingredient::display).toList(),
            new SlotDisplay.ItemStackSlotDisplay(this.result),
            new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
        ));
    }
}
