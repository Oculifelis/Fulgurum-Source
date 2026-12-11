package com.oculifelis.fulgurum.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.fulgurum.content.FulgurumContent;
import com.oculifelis.fulgurum.content.RodTuning;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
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

import java.util.List;

/**
 * A Fulgurite Rod and a tuned Arc Fork make a tuned rod; the fork stays in the grid (week 12).
 * Recipe JSON: {@code {"type":"fulgurum:tune_rod"}}.
 */
public class TuneRodRecipe extends NormalCraftingRecipe {
    public static final MapCodec<TuneRodRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
        CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo)
    ).apply(i, TuneRodRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TuneRodRecipe> STREAM_CODEC = StreamCodec.composite(
        Recipe.CommonInfo.STREAM_CODEC, o -> o.commonInfo,
        CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> o.bookInfo,
        TuneRodRecipe::new
    );

    public static final RecipeSerializer<TuneRodRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public TuneRodRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo) {
        super(commonInfo, bookInfo);
    }

    @Override
    public RecipeSerializer<TuneRodRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(List.of(Ingredient.of(FulgurumItems.FULGURITE_ROD.get()), Ingredient.of(FulgurumContent.ARC_FORK.get())));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return rod(input) >= 0 && fork(input) >= 0 && input.ingredientCount() == 2;
    }

    private static int rod(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) if (input.getItem(i).is(FulgurumItems.FULGURITE_ROD.get())) return i;
        return -1;
    }

    private static int fork(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.is(FulgurumContent.ARC_FORK.get()) && s.has(FulgurumComponents.ARC_TUNE.get())) return i;
        }
        return -1;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        int r = rod(input);
        int f = fork(input);
        if (r < 0 || f < 0) return ItemStack.EMPTY;
        ItemStack out = input.getItem(r).copyWithCount(1);
        RodTuning.tuneRod(input.getItem(f), out);
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> out = CraftingRecipe.defaultCraftingReminder(input);
        int f = fork(input);
        if (f >= 0) out.set(f, input.getItem(f).copyWithCount(1));
        return out;
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new ShapelessCraftingRecipeDisplay(
            List.of(new SlotDisplay.ItemSlotDisplay(FulgurumItems.FULGURITE_ROD.get()),
                new SlotDisplay.ItemSlotDisplay(FulgurumContent.ARC_FORK.get())),
            new SlotDisplay.ItemSlotDisplay(FulgurumItems.FULGURITE_ROD.get()),
            new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
        ));
    }
}
