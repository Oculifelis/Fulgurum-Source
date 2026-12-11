package com.oculifelis.fulgurum.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.data.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Coats a placed block from the glaze_coating rule (Calcined Saltstone, Vitrified Basalt) into its glazed form. */
public class GlazeSlurryItem extends Item {
    public GlazeSlurryItem(Properties props) {
        super(props);
    }

    /** The glazed block for {@code state}, or null when the coating rule has no entry for it. */
    public static Block coatedForm(BlockState state) {
        JsonElement list = Rules.GLAZE_COATING.obj().get("coatings");
        if (list == null || !list.isJsonArray()) return null;
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        for (JsonElement e : list.getAsJsonArray()) {
            if (!e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            if (!id.equals(Rules.s(o, "from", ""))) continue;
            Identifier to = Identifier.tryParse(Rules.s(o, "to", ""));
            return to == null ? null : BuiltInRegistries.BLOCK.getOptional(to).orElse(null);
        }
        return null;
    }

    /** Coats the block at {@code pos}; true when it changed. */
    public static boolean coat(Level level, BlockPos pos) {
        Block to = coatedForm(level.getBlockState(pos));
        if (to == null) return false;
        level.setBlockAndUpdate(pos, to.defaultBlockState());
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                8, 0.4, 0.4, 0.4, 0.0);
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (coatedForm(level.getBlockState(pos)) == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        coat(level, pos);
        ItemStack stack = ctx.getItemInHand();
        Player player = ctx.getPlayer();
        if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
