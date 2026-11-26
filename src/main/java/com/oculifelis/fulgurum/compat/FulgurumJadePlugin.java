package com.oculifelis.fulgurum.compat;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.mechanic.Assay;
import com.oculifelis.fulgurum.world.CatcherSpireBlock;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.ReactionAccentBlock;
import com.oculifelis.fulgurum.world.ReactionAccentBlockEntity;
import com.oculifelis.fulgurum.world.ReactionBasinBlock;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import com.oculifelis.fulgurum.world.ReactionPedestalBlock;
import com.oculifelis.fulgurum.world.ReactionPedestalBlockEntity;
import com.oculifelis.fulgurum.world.WardingCairnBlock;
import com.oculifelis.fulgurum.world.WardingCairnBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.List;

@WailaPlugin
public class FulgurumJadePlugin implements IWailaPlugin {
    public static final Identifier SPIRE_UID = Fulgurum.id("catcher_spire");
    public static final Identifier BASIN_UID = Fulgurum.id("reaction_basin");
    public static final Identifier CAIRN_UID = Fulgurum.id("warding_cairn");
    public static final Identifier ACCENT_UID = Fulgurum.id("reaction_accent");
    public static final Identifier PEDESTAL_UID = Fulgurum.id("reaction_pedestal");
    public static final Identifier ASSAY_UID = Fulgurum.id("assay");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(SpireDataProvider.INSTANCE, CatcherSpireBlockEntity.class);
        registration.registerBlockDataProvider(BasinDataProvider.INSTANCE, ReactionBasinBlockEntity.class);
        registration.registerBlockDataProvider(CairnDataProvider.INSTANCE, WardingCairnBlockEntity.class);
        registration.registerBlockDataProvider(AccentDataProvider.INSTANCE, ReactionAccentBlockEntity.class);
        registration.registerEntityDataProvider(AssayDataProvider.INSTANCE, LivingEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SpireClientProvider.INSTANCE, CatcherSpireBlock.class);
        registration.registerBlockComponent(BasinClientProvider.INSTANCE, ReactionBasinBlock.class);
        registration.registerBlockComponent(CairnClientProvider.INSTANCE, WardingCairnBlock.class);
        registration.registerBlockComponent(AccentClientProvider.INSTANCE, ReactionAccentBlock.class);
        registration.registerBlockComponent(PedestalClientProvider.INSTANCE, ReactionPedestalBlock.class);
        registration.registerEntityComponent(AssayClientProvider.INSTANCE, LivingEntity.class);
    }

    public record SpireData(String reaction, int count, int radius) {
        public static final StreamCodec<RegistryFriendlyByteBuf, SpireData> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SpireData::reaction,
            ByteBufCodecs.VAR_INT, SpireData::count,
            ByteBufCodecs.VAR_INT, SpireData::radius,
            SpireData::new
        );
    }

    public record BasinData(String element, int charges, String held, boolean crucible) {
        public static final StreamCodec<RegistryFriendlyByteBuf, BasinData> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, BasinData::element,
            ByteBufCodecs.VAR_INT, BasinData::charges,
            ByteBufCodecs.STRING_UTF8, BasinData::held,
            ByteBufCodecs.BOOL, BasinData::crucible,
            BasinData::new
        );
    }

    public record CairnData(String reaction, boolean tempered, int radius, int bonus) {
        public static final StreamCodec<RegistryFriendlyByteBuf, CairnData> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CairnData::reaction,
            ByteBufCodecs.BOOL, CairnData::tempered,
            ByteBufCodecs.VAR_INT, CairnData::radius,
            ByteBufCodecs.VAR_INT, CairnData::bonus,
            CairnData::new
        );
    }

    private enum SpireDataProvider implements StreamServerDataProvider<BlockAccessor, SpireData> {
        INSTANCE;

        @Override
        public SpireData streamData(BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof CatcherSpireBlockEntity spire) {
                String r = spire.storedReaction() == null ? "" : spire.storedReaction().getPath();
                return new SpireData(r, spire.storedCount(), CatcherSpireBlockEntity.DEFAULT_RADIUS);
            }
            return new SpireData("", 0, CatcherSpireBlockEntity.DEFAULT_RADIUS);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SpireData> streamCodec() {
            return SpireData.CODEC;
        }

        @Override
        public Identifier getUid() {
            return SPIRE_UID;
        }
    }

    private enum SpireClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            SpireData data = SpireDataProvider.INSTANCE.decodeFromData(accessor).orElseGet(() -> SpireDataProvider.INSTANCE.streamData(accessor));
            String r = data.reaction().isEmpty() ? "none" : data.reaction();
            tooltip.add(Component.translatable("jade.fulgurum.spire_stored", r, data.count()).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("jade.fulgurum.radius", data.radius()).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public Identifier getUid() {
            return SPIRE_UID;
        }
    }

    private enum BasinDataProvider implements StreamServerDataProvider<BlockAccessor, BasinData> {
        INSTANCE;

        @Override
        public BasinData streamData(BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof ReactionBasinBlockEntity basin) {
                String held = "";
                if (basin.hasHeldItem()) {
                    held = basin.heldItem().getHoverName().getString();
                    if (basin.heldCount() > 1) held += " x" + basin.heldCount();
                }
                return new BasinData(basin.primedElement(), basin.charges(), held, basin.crucibleFormed());
            }
            return new BasinData("", 0, "", false);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BasinData> streamCodec() {
            return BasinData.CODEC;
        }

        @Override
        public Identifier getUid() {
            return BASIN_UID;
        }
    }

    private enum BasinClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BasinData data = BasinDataProvider.INSTANCE.decodeFromData(accessor).orElseGet(() -> BasinDataProvider.INSTANCE.streamData(accessor));
            String el = data.element().isBlank() ? "none" : Assay.elementLabel(data.element());
            tooltip.add(Component.translatable("jade.fulgurum.basin_primed", el, data.charges()).withStyle(ChatFormatting.GOLD));
            if (!data.held().isEmpty()) {
                tooltip.add(Component.translatable("jade.fulgurum.basin_held", data.held()).withStyle(ChatFormatting.GRAY));
            }
            if (data.crucible()) {
                tooltip.add(Component.translatable("jade.fulgurum.crucible_formed").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }

        @Override
        public Identifier getUid() {
            return BASIN_UID;
        }
    }

    private enum CairnDataProvider implements StreamServerDataProvider<BlockAccessor, CairnData> {
        INSTANCE;

        @Override
        public CairnData streamData(BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof WardingCairnBlockEntity cairn) {
                String r = cairn.reactionId() == null ? "" : cairn.reactionId().getPath();
                return new CairnData(r, cairn.tempered(), cairn.effectiveRadius(), cairn.pedestalBonus());
            }
            return new CairnData("", false, 8, 0);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CairnData> streamCodec() {
            return CairnData.CODEC;
        }

        @Override
        public Identifier getUid() {
            return CAIRN_UID;
        }
    }

    private enum CairnClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CairnData data = CairnDataProvider.INSTANCE.decodeFromData(accessor).orElseGet(() -> CairnDataProvider.INSTANCE.streamData(accessor));
            String r = data.reaction().isEmpty() ? "none" : data.reaction();
            tooltip.add(Component.translatable("jade.fulgurum.cairn_rule", r).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("jade.fulgurum.radius", data.radius()).withStyle(ChatFormatting.GRAY));
            if (data.bonus() > 0) {
                tooltip.add(Component.translatable("jade.fulgurum.pedestal_bonus", data.bonus()).withStyle(ChatFormatting.GRAY));
            }
            if (data.tempered()) {
                tooltip.add(Component.translatable("tooltip.fulgurum.tempered").withStyle(ChatFormatting.GOLD));
            }
        }

        @Override
        public Identifier getUid() {
            return CAIRN_UID;
        }
    }

    private enum AccentDataProvider implements StreamServerDataProvider<BlockAccessor, String> {
        INSTANCE;

        @Override
        public String streamData(BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof ReactionAccentBlockEntity accent && accent.reactionId() != null) {
                return accent.reactionId().getPath();
            }
            return "";
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, String> streamCodec() {
            return ByteBufCodecs.STRING_UTF8.cast();
        }

        @Override
        public Identifier getUid() {
            return ACCENT_UID;
        }
    }

    private enum AccentClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            String r = AccentDataProvider.INSTANCE.decodeFromData(accessor).orElseGet(() -> AccentDataProvider.INSTANCE.streamData(accessor));
            if (!r.isEmpty()) {
                tooltip.add(Component.translatable("jade.fulgurum.accent_tint", r).withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public Identifier getUid() {
            return ACCENT_UID;
        }
    }
    /** The pedestal's item is synced to the client already, so no server data is needed. */
    private enum PedestalClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof ReactionPedestalBlockEntity pedestal && !pedestal.item().isEmpty()) {
                tooltip.add(Component.translatable("jade.fulgurum.pedestal_item", pedestal.item().getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public Identifier getUid() {
            return PEDESTAL_UID;
        }
    }

    public record AssayData(List<String> auras, List<String> affinities, List<String> types) {
        public static final StreamCodec<RegistryFriendlyByteBuf, AssayData> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AssayData::auras,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AssayData::affinities,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AssayData::types,
            AssayData::new
        );
        static final AssayData EMPTY = new AssayData(List.of(), List.of(), List.of());
    }

    private enum AssayDataProvider implements StreamServerDataProvider<EntityAccessor, AssayData> {
        INSTANCE;

        @Override
        public boolean shouldRequestData(EntityAccessor accessor) {
            return Assay.holdsGlass(accessor.getPlayer());
        }

        @Override
        public AssayData streamData(EntityAccessor accessor) {
            if (accessor.getEntity() instanceof LivingEntity living) {
                return new AssayData(Assay.auras(living), Assay.affinities(living), Assay.creatureTypes(living));
            }
            return AssayData.EMPTY;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AssayData> streamCodec() {
            return AssayData.CODEC;
        }

        @Override
        public Identifier getUid() {
            return ASSAY_UID;
        }
    }

    private enum AssayClientProvider implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!Assay.holdsGlass(accessor.getPlayer())) return;
            AssayData data = AssayDataProvider.INSTANCE.decodeFromData(accessor).orElse(null);
            if (data == null) return;
            for (String aura : data.auras()) {
                String[] p = aura.split("\\|", 2);
                tooltip.add(Component.translatable("jade.fulgurum.assay_aura", Assay.elementLabel(p[0]), p.length > 1 ? p[1] : "1").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            for (String aff : data.affinities()) {
                String[] p = aff.split("\\|", 2);
                if (p.length > 1 && "immune".equals(p[1])) {
                    tooltip.add(Component.translatable("jade.fulgurum.assay_immune", Assay.elementLabel(p[0])).withStyle(ChatFormatting.BLUE));
                } else {
                    tooltip.add(Component.translatable("jade.fulgurum.assay_resist", Assay.elementLabel(p[0]), p.length > 1 ? p[1] : "?").withStyle(ChatFormatting.BLUE));
                }
            }
            if (!data.types().isEmpty()) {
                tooltip.add(Component.translatable("jade.fulgurum.assay_types", String.join(", ", data.types())).withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public Identifier getUid() {
            return ASSAY_UID;
        }
    }
}
