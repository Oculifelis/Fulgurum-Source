package com.oculifelis.fulgurum.compat;

import com.fundamentum.port.FId;
import com.fundamentum.port.FVanilla;
import com.fundamentum.recipeview.RecipeViews;
import com.fundamentum.recipeview.ViewCategory;
import com.oculifelis.fulgurum.data.BasinReagent;
import com.oculifelis.fulgurum.data.BasinTransmutation;
import com.oculifelis.fulgurum.data.CrucibleRecipe;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.registry.FulgurumBlocks;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class FulgurumRecipeViews {
    private FulgurumRecipeViews() {}

    public static void init() {
        // Subtype interpreters so JEI distinguishes every Reaction Shard, Salt, Core, and Prism
        RecipeViews.subtypes(FulgurumItems.REACTION_SHARD, FulgurumRecipeViews::reactionSubtype);
        RecipeViews.subtypes(FulgurumItems.REACTION_SALT, FulgurumRecipeViews::reactionSubtype);
        RecipeViews.subtypes(FulgurumItems.TEMPERED_CORE, FulgurumRecipeViews::reactionSubtype);
        RecipeViews.subtypes(FulgurumItems.REACTION_PRISM, FulgurumRecipeViews::reactionSubtype);
        RecipeViews.subtypes(FulgurumItems.REACTION_PHIAL, FulgurumRecipeViews::reactionSubtype);
        RecipeViews.subtypes(FulgurumItems.ELEMENTAL_AMPOULE, stack -> {
            Identifier id = stack.get(FulgurumComponents.ELEMENT_ID.get());
            return id == null ? "none" : id.toString();
        });

        // Category 1: Reaction Crystallization (Spire / Rod / Basin)
        ViewCategory<ReactionEntry> crystalCat = RecipeViews.category("fulgurum:reaction_crystallization");
        int inA = crystalCat.input(14, 18);
        int inB = crystalCat.input(38, 18);
        int outShard = crystalCat.output(96, 18);
        crystalCat
            .title(Component.translatable("jei.fulgurum.reaction_crystallization"))
            .icon(() -> new ItemStack(FulgurumBlocks.CATCHER_SPIRE.get()))
            .size(136, 56)
            .arrow(64, 18, 40)
            .catalysts(() -> List.of(
                new ItemStack(FulgurumBlocks.CATCHER_SPIRE.get()),
                new ItemStack(FulgurumBlocks.REACTION_BASIN.get()),
                new ItemStack(FulgurumItems.FULGURITE_ROD.get())
            ))
            .recipes(FulgurumTables::allReactions)
            .key(entry -> entry.reaction().toString())
            .fill((entry, recipe) -> {
                if (entry.basinInputs().size() >= 2) {
                    recipe.items(inA, reagentSamples(entry.basinInputs().get(0)));
                    recipe.items(inB, reagentSamples(entry.basinInputs().get(1)));
                }
                recipe.item(outShard, FulgurumItems.createShard(entry.reaction(), entry.basinYield()));
                recipe.text(Component.translatable(entry.nameKey()), 4);
                recipe.text(Component.translatable("jei.fulgurum.reaction_id", entry.reaction().toString()), 42);
            });

        // Category 2: Basin Transmutation
        ViewCategory<BasinTransmutation> basinCat = RecipeViews.category("fulgurum:basin_transmutation");
        int transIn = basinCat.input(14, 18);
        int transShard = basinCat.input(38, 18);
        int transOut = basinCat.output(96, 18);
        basinCat
            .title(Component.translatable("jei.fulgurum.basin_transmutation"))
            .icon(() -> new ItemStack(FulgurumBlocks.REACTION_BASIN.get()))
            .size(136, 56)
            .arrow(64, 18, 40)
            .catalysts(() -> List.of(new ItemStack(FulgurumBlocks.REACTION_BASIN.get())))
            .recipes(() -> FulgurumTables.BASIN_TRANSMUTATIONS.entries().values())
            .key(t -> t.reaction() + "_" + t.outputItem())
            .fill((t, recipe) -> {
                List<ItemStack> inputs = new ArrayList<>();
                for (Identifier id : t.input().ids()) {
                    Item it = FVanilla.item(FId.from(id));
                    if (it != null) inputs.add(new ItemStack(it));
                }
                if (!inputs.isEmpty()) recipe.items(transIn, inputs);
                recipe.item(transShard, FulgurumItems.createShard(t.reaction(), 1));
                Item outItem = FVanilla.item(FId.from(t.outputItem()));
                if (outItem != null) {
                    recipe.item(transOut, new ItemStack(outItem, t.outputCount()));
                }
                recipe.text(Component.translatable("jei.fulgurum.basin_requires", t.reaction().getPath()), 42);
            });

        // Category 3: Vitreous Crucible (crucible-only recipes, whole batch at once)
        ViewCategory<CrucibleRecipe> crucibleCat = RecipeViews.category("fulgurum:crucible");
        int cruIn = crucibleCat.input(14, 18);
        int cruShard = crucibleCat.input(38, 18);
        int cruOut = crucibleCat.output(96, 18);
        crucibleCat
            .title(Component.translatable("jei.fulgurum.crucible"))
            .icon(() -> new ItemStack(FulgurumBlocks.REACTION_BASIN.get()))
            .size(136, 56)
            .arrow(64, 18, 40)
            .catalysts(() -> List.of(new ItemStack(FulgurumBlocks.REACTION_BASIN.get()),
                new ItemStack(FulgurumBlocks.FULGURITE_GRATE.get())))
            .recipes(() -> FulgurumTables.CRUCIBLE_RECIPES.entries().values())
            .key(r -> "crucible_" + r.reaction() + "_" + r.outputItem())
            .fill((r, recipe) -> {
                List<ItemStack> inputs = new ArrayList<>();
                for (Identifier id : r.input().ids()) {
                    Item it = FVanilla.item(FId.from(id));
                    if (it != null) inputs.add(new ItemStack(it));
                }
                if (!inputs.isEmpty()) recipe.items(cruIn, inputs);
                recipe.item(cruShard, FulgurumItems.createShard(r.reaction(), 1));
                Item outItem = FVanilla.item(FId.from(r.outputItem()));
                if (outItem != null) recipe.item(cruOut, new ItemStack(outItem, r.outputCount()));
                recipe.text(Component.translatable("jei.fulgurum.basin_requires", r.reaction().getPath()), 42);
                recipe.text(Component.translatable("jei.fulgurum.crucible.batch", r.maxBatch()), 4);
            });

        // Basalt Mortar grinds
        ViewCategory<com.oculifelis.fulgurum.data.MortarRecipe> mortarCat = RecipeViews.category("fulgurum:mortar_grinding");
        int morIn = mortarCat.input(14, 18);
        int morTool = mortarCat.input(38, 18);
        int morOut = mortarCat.output(96, 18);
        mortarCat
            .title(Component.translatable("jei.fulgurum.mortar_grinding"))
            .icon(() -> new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.BASALT_MORTAR.get()))
            .size(136, 56)
            .arrow(64, 18, 40)
            .catalysts(() -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.BASALT_MORTAR.get())))
            .recipes(() -> FulgurumTables.MORTAR_GRINDING.entries().values())
            .key(r -> "mortar_" + r.resultItem() + "_" + r.ingredient().ids())
            .fill((r, recipe) -> {
                List<ItemStack> inputs = new ArrayList<>();
                for (Identifier id : r.ingredient().ids()) {
                    Item it = FVanilla.item(FId.from(id));
                    if (it != null) inputs.add(r.example(it));
                }
                if (!inputs.isEmpty()) recipe.items(morIn, inputs);
                recipe.item(morTool, new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.STONE_PESTLE.get()));
                Item outItem = FVanilla.item(FId.from(r.resultItem()));
                if (outItem != null) recipe.item(morOut, new ItemStack(outItem, r.resultCount()));
                recipe.text(Component.translatable("jei.fulgurum.mortar_grinding.strokes", r.strokes()), 42);
                if (r.scaleByGrade()) recipe.text(Component.translatable("jei.fulgurum.mortar_grinding.graded"), 4);
            });

        // Info pages in JEI
        RecipeViews.info(
            () -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.GLAZE_SLURRY.get()),
                new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.SALT_GLAZED_BRICK.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.glaze_slurry"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.ASSAYING_MONOCLE.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.assaying_monocle"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.PORTAL_CRADLE_ITEM.get()),
                new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.CRADLE_ANCHOR.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.portal_cradles"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.VITRIFIED_AMPOULE.get()), new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.FUSED_GLASS_PHIAL.get()),
                new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.VITRIFIED_GLASS.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.vitrified_ampoules"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.CAIRN_CORRIDOR_LENS.get()), new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.CAIRN_FOCUS_RING.get()),
                new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.LENS_FRAME.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.cairn_lenses"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.SPIRE_CONDUIT.get()),
                new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.BRASS_LINK_CAP.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.spire_extenders"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumBlocks.CATCHER_SPIRE.get()), new ItemStack(FulgurumItems.FULGURITE_ROD.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.capture"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumBlocks.WARDING_CAIRN.get()), new ItemStack(FulgurumItems.REACTION_PRISM.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.apply"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumItems.GROUNDING_BAND.get()), new ItemStack(FulgurumItems.TASTERS_CHARM.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.curios"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumItems.ELEMENTAL_AMPOULE.get()), new ItemStack(FulgurumItems.REACTION_PHIAL.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.ampoules"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumBlocks.REACTION_BASIN.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.crucible"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumBlocks.REACTION_PEDESTAL.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.pedestal"))
        );
        RecipeViews.info(
            () -> List.of(new ItemStack(FulgurumItems.REFRACTION_MONOCLE.get())),
            () -> List.of(Component.translatable("jei.fulgurum.info.monocle"))
        );
        // Weeks 11 to 18: one info page per item, keyed by its id
        for (String name : List.of("ward_gate_jamb", "arc_fork", "fieldbook_press", "specimen_slip", "specimen_case",
            "lunar_crucible_tray", "salt_mill", "spice_rack", "breather_siphon", "core_locket", "conductive_tile", "signal_prism", "arc_compass", "shatter_salt", "crystal_striker_plate", "lightning_catcher", "basalt_pedestal", "assayers_kit", "triad_core")) {
            RecipeViews.info(
                () -> {
                    Item item = FVanilla.item(FId.from(com.oculifelis.fulgurum.Fulgurum.id(name)));
                    return item == null ? List.<ItemStack>of() : List.of(new ItemStack(item));
                },
                () -> List.of(Component.translatable("jei.fulgurum.info." + name))
            );
        }
    }

    private static String reactionSubtype(ItemStack stack) {
        Identifier id = FulgurumItems.reactionId(stack);
        return id == null ? "none" : id.toString();
    }

    private static List<ItemStack> reagentSamples(String element) {
        List<ItemStack> out = new ArrayList<>();
        for (BasinReagent reagent : FulgurumTables.BASIN_REAGENTS.entries().values()) {
            if (!reagent.element().equals(element)) continue;
            var level = net.minecraft.client.Minecraft.getInstance().level;
            out.addAll(reagent.displayStacks(level == null ? null : level.registryAccess()));
        }
        return out;
    }
}
