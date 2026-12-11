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
        registration.registerBlockDataProvider(InfoDataProvider.INSTANCE, net.minecraft.world.level.block.entity.BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SpireClientProvider.INSTANCE, CatcherSpireBlock.class);
        registration.registerBlockComponent(BasinClientProvider.INSTANCE, ReactionBasinBlock.class);
        registration.registerBlockComponent(CairnClientProvider.INSTANCE, WardingCairnBlock.class);
        registration.registerBlockComponent(AccentClientProvider.INSTANCE, ReactionAccentBlock.class);
        registration.registerBlockComponent(PedestalClientProvider.INSTANCE, ReactionPedestalBlock.class);
        registration.registerEntityComponent(AssayClientProvider.INSTANCE, LivingEntity.class);
        registration.registerBlockComponent(InfoClientProvider.INSTANCE, net.minecraft.world.level.block.Block.class);
        registration.registerBlockComponent(GlazeClientProvider.INSTANCE, net.minecraft.world.level.block.Block.class);
        registration.registerBlockComponent(TileClientProvider.INSTANCE, net.minecraft.world.level.block.Block.class);
    }

    public static final Identifier INFO_UID = Fulgurum.id("info");
    public static final Identifier GLAZE_UID = Fulgurum.id("ward_blocker");

    /** A ward blocker within 12 blocks of a Warding Cairn holding a rule shows that it stops cairn fields. */
    private enum GlazeClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!com.oculifelis.fulgurum.content.WardGlaze.isBlocker(accessor.getBlockState())) return;
            net.minecraft.core.BlockPos pos = accessor.getPosition();
            net.minecraft.world.level.Level level = accessor.getLevel();
            for (int cx = (pos.getX() - 12) >> 4; cx <= (pos.getX() + 12) >> 4; cx++) {
                for (int cz = (pos.getZ() - 12) >> 4; cz <= (pos.getZ() + 12) >> 4; cz++) {
                    if (!level.hasChunk(cx, cz)) continue;
                    for (net.minecraft.world.level.block.entity.BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                        if (be instanceof WardingCairnBlockEntity cairn && cairn.reactionId() != null
                            && cairn.getBlockPos().distSqr(pos) <= 144) {
                            tooltip.add(Component.translatable("jade.fulgurum.blocks_cairn_fields").withStyle(ChatFormatting.AQUA));
                            return;
                        }
                    }
                }
            }
        }

        @Override
        public Identifier getUid() {
            return GLAZE_UID;
        }
    }

    public static final Identifier TILE_UID = Fulgurum.id("conductive_tile");

    /** A Conductive Tile shows the spire or stake its run leads to (week 18). */
    private enum TileClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!accessor.getBlockState().is(com.oculifelis.fulgurum.content.FulgurumContent.CONDUCTIVE_TILE.get())) return;
            var level = accessor.getLevel();
            var pos = accessor.getPosition();
            var r = com.oculifelis.fulgurum.content.ConductiveFloor.routeFrom(level, pos,
                be -> be instanceof CatcherSpireBlockEntity || be instanceof com.oculifelis.fulgurum.content.GroundStakeBlockEntity);
            if (r == null) {
                tooltip.add(Component.translatable("jade.fulgurum.tile_unconnected").withStyle(ChatFormatting.GRAY));
                return;
            }
            long dist = Math.round(Math.sqrt(r.endpoint().distSqr(pos)));
            String key = level.getBlockEntity(r.endpoint()) instanceof CatcherSpireBlockEntity
                ? "jade.fulgurum.tile_spire" : "jade.fulgurum.tile_stake";
            tooltip.add(Component.translatable(key, dist).withStyle(ChatFormatting.AQUA));
        }

        @Override
        public Identifier getUid() {
            return TILE_UID;
        }
    }

    /** Lines from any Fulgurum block entity that implements {@link com.oculifelis.fulgurum.world.JadeInfo}. */
    private enum InfoDataProvider implements StreamServerDataProvider<BlockAccessor, List<Component>> {
        INSTANCE;

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof com.oculifelis.fulgurum.world.JadeInfo;
        }

        @Override
        public List<Component> streamData(BlockAccessor accessor) {
            List<Component> out = new java.util.ArrayList<>();
            if (accessor.getBlockEntity() instanceof com.oculifelis.fulgurum.world.JadeInfo info) info.jadeLines(out::add);
            return out;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, List<Component>> streamCodec() {
            return net.minecraft.network.chat.ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list());
        }

        @Override
        public Identifier getUid() {
            return INFO_UID;
        }
    }

    private enum InfoClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof com.oculifelis.fulgurum.world.JadeInfo)) return;
            InfoDataProvider.INSTANCE.decodeFromData(accessor).ifPresent(lines -> lines.forEach(tooltip::add));
        }

        @Override
        public Identifier getUid() {
            return INFO_UID;
        }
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
