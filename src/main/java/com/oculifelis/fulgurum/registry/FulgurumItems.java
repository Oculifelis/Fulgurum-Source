package com.oculifelis.fulgurum.registry;

import com.fundamentum.guide.book.GuideBooks;
import com.fundamentum.port.FId;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.AmpouleEntry;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.Supplier;

public final class FulgurumItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Fulgurum.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Fulgurum.MODID);

    public static final DeferredHolder<Item, ReactionCrystalItem> REACTION_SHARD = register(
        "reaction_shard",
        props -> new ReactionCrystalItem(props, "item.fulgurum.reaction_shard.named"),
        () -> new Item.Properties().stacksTo(64)
    );

    public static final DeferredHolder<Item, ReactionCrystalItem> REACTION_SALT = register(
        "reaction_salt",
        props -> new ReactionCrystalItem(props, "item.fulgurum.reaction_salt.named"),
        () -> new Item.Properties().stacksTo(64)
    );

    public static final DeferredHolder<Item, ReactionCrystalItem> TEMPERED_CORE = register(
        "tempered_core",
        props -> new ReactionCrystalItem(props, "item.fulgurum.tempered_core.named"),
        () -> new Item.Properties().stacksTo(16).rarity(Rarity.RARE).fireResistant()
            .component(FulgurumComponents.TEMPERED.get(), true)
    );

    public static final DeferredHolder<Item, Item> FULGURITE_ROD = register(
        "fulgurite_rod",
        com.oculifelis.fulgurum.content.FulguriteRodItem::new,
        () -> new Item.Properties().stacksTo(1)
    );

    public static final DeferredHolder<Item, Item> ASSAYING_GLASS = register(
        "assaying_glass",
        Item::new,
        () -> new Item.Properties().stacksTo(1)
    );

    // Curios accessories
    public static final DeferredHolder<Item, ReactionPrismItem> REACTION_PRISM = register(
        "reaction_prism",
        ReactionPrismItem::new,
        () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredHolder<Item, Item> GROUNDING_BAND = register(
        "grounding_band",
        Item::new,
        () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredHolder<Item, Item> TASTERS_CHARM = register(
        "tasters_charm",
        Item::new,
        () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredHolder<Item, ThrownVialItem> ELEMENTAL_AMPOULE = register(
        "elemental_ampoule",
        props -> new ThrownVialItem(props, true),
        () -> new Item.Properties().stacksTo(16)
    );

    public static final DeferredHolder<Item, ThrownVialItem> REACTION_PHIAL = register(
        "reaction_phial",
        props -> new ThrownVialItem(props, false),
        () -> new Item.Properties().stacksTo(16)
    );

    public static final DeferredHolder<Item, ReactionArrowItem> REACTION_ARROW = register(
        "reaction_arrow",
        ReactionArrowItem::new,
        () -> new Item.Properties()
    );

    public static final DeferredHolder<Item, Item> REFRACTION_MONOCLE = register(
        "refraction_monocle",
        Item::new,
        () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FULGURUM_TAB = TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fulgurum"))
            .icon(() -> new ItemStack(FULGURITE_ROD.get()))
            .displayItems((params, output) -> {
                output.accept(createFieldbook());
                output.accept(new ItemStack(FULGURITE_ROD.get()));
                output.accept(new ItemStack(ASSAYING_GLASS.get()));
                output.accept(new ItemStack(REACTION_PRISM.get()));
                output.accept(new ItemStack(GROUNDING_BAND.get()));
                output.accept(new ItemStack(TASTERS_CHARM.get()));
                output.accept(new ItemStack(REFRACTION_MONOCLE.get()));
                for (AmpouleEntry ampoule : FulgurumTables.allAmpoules()) {
                    output.accept(createAmpoule(ampoule.id(), 1));
                }
                for (ReactionEntry entry : FulgurumTables.allReactions()) {
                    output.accept(createShard(entry.reaction(), 1));
                    output.accept(createSalt(entry.reaction(), 1));
                    output.accept(createCore(entry.reaction(), 1));
                    output.accept(createPhial(entry.reaction(), 1));
                    output.accept(createArrow(entry.reaction(), 1));
                    ItemStack vitrified = new ItemStack(com.oculifelis.fulgurum.content.FulgurumContent.VITRIFIED_AMPOULE.get());
                    vitrified.set(FulgurumComponents.REACTION_ID.get(), entry.reaction());
                    output.accept(vitrified);
                }
                FulgurumAdditions.fillTab(output);
                for (DeferredHolder<Item, BlockItem> blockItem : FulgurumBlocks.blockItems()) {
                    output.accept(new ItemStack(blockItem.get()));
                }
            })
            .build()
    );

    private FulgurumItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static ItemStack createShard(Identifier reactionId, int count) {
        ItemStack stack = new ItemStack(REACTION_SHARD.get(), count);
        stack.set(FulgurumComponents.REACTION_ID.get(), reactionId);
        return stack;
    }

    public static ItemStack createSalt(Identifier reactionId, int count) {
        ItemStack stack = new ItemStack(REACTION_SALT.get(), count);
        stack.set(FulgurumComponents.REACTION_ID.get(), reactionId);
        return stack;
    }

    public static ItemStack createCore(Identifier reactionId, int count) {
        ItemStack stack = new ItemStack(TEMPERED_CORE.get(), count);
        stack.set(FulgurumComponents.REACTION_ID.get(), reactionId);
        stack.set(FulgurumComponents.TEMPERED.get(), true);
        return stack;
    }

    public static ItemStack createAmpoule(Identifier ampouleId, int count) {
        ItemStack stack = new ItemStack(ELEMENTAL_AMPOULE.get(), count);
        stack.set(FulgurumComponents.ELEMENT_ID.get(), ampouleId);
        return stack;
    }

    public static ItemStack createPhial(Identifier reactionId, int count) {
        ItemStack stack = new ItemStack(REACTION_PHIAL.get(), count);
        stack.set(FulgurumComponents.REACTION_ID.get(), reactionId);
        return stack;
    }

    public static ItemStack createArrow(Identifier reactionId, int count) {
        ItemStack stack = new ItemStack(REACTION_ARROW.get(), count);
        stack.set(FulgurumComponents.REACTION_ID.get(), reactionId);
        ReactionArrowItem.tint(stack);
        return stack;
    }

    public static ItemStack createFieldbook() {
        return GuideBooks.stack(FId.of(Fulgurum.MODID, "fieldbook"));
    }

    public static Identifier reactionId(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(FulgurumComponents.REACTION_ID.get());
    }

    private static <I extends Item> DeferredHolder<Item, I> register(
        String name,
        Function<Item.Properties, I> factory,
        Supplier<Item.Properties> propsSupplier
    ) {
        Identifier id = Fulgurum.id(name);
        return ITEMS.register(name, () -> factory.apply(
            propsSupplier.get().setId(ResourceKey.create(Registries.ITEM, id))
        ));
    }
}
