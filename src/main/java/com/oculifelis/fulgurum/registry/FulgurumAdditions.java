package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.content.FulgurumContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Registration helpers for the tools and devices added in the 1.3.0 content plan. Entries are declared in
 * {@link FulgurumContent}; this class keeps the registers and the creative tab order.
 */
public final class FulgurumAdditions {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Fulgurum.MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, Fulgurum.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Fulgurum.MODID);

    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, Fulgurum.MODID);

    private static final List<Supplier<? extends Item>> TAB = new ArrayList<>();

    private FulgurumAdditions() {}

    public static void register(IEventBus bus) {
        FulgurumContent.init();
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ATTACHMENTS.register(bus);
    }

    public static void fillTab(CreativeModeTab.Output output) {
        for (Supplier<? extends Item> item : TAB) output.accept(new ItemStack(item.get()));
    }

    public static <I extends Item> DeferredHolder<Item, I> item(String name, Function<Item.Properties, I> factory,
                                                             Supplier<Item.Properties> props) {
        Identifier id = Fulgurum.id(name);
        DeferredHolder<Item, I> holder = ITEMS.register(name, () -> factory.apply(
            props.get().setId(ResourceKey.create(Registries.ITEM, id))));
        TAB.add(holder);
        return holder;
    }

    public static DeferredHolder<Item, Item> item(String name, Supplier<Item.Properties> props) {
        return item(name, Item::new, props);
    }

    public static <B extends Block> DeferredHolder<Block, B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                                 Supplier<BlockBehaviour.Properties> props) {
        Identifier id = Fulgurum.id(name);
        DeferredHolder<Block, B> block = BLOCKS.register(name, () -> factory.apply(
            props.get().setId(ResourceKey.create(Registries.BLOCK, id))));
        DeferredHolder<Item, BlockItem> item = ITEMS.register(name, () -> new BlockItem(block.get(),
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        TAB.add(item);
        return block;
    }

    /** A block with no default item; its item is registered by hand (for a custom item class). */
    public static <B extends Block> DeferredHolder<Block, B> blockOnly(String name, Function<BlockBehaviour.Properties, B> factory,
                                                                     Supplier<BlockBehaviour.Properties> props) {
        Identifier id = Fulgurum.id(name);
        return BLOCKS.register(name, () -> factory.apply(props.get().setId(ResourceKey.create(Registries.BLOCK, id))));
    }

    @SafeVarargs
    public static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> blockEntity(
        String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block>... blocks) {
        return BLOCK_ENTITIES.register(name, () -> {
            Block[] arr = new Block[blocks.length];
            for (int i = 0; i < blocks.length; i++) arr[i] = blocks[i].get();
            return new BlockEntityType<>(factory, Set.of(arr));
        });
    }
}
