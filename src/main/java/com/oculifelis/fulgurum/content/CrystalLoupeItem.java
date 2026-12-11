package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Grades an ungraded stack of Reaction Shards held in the other hand, reads the grade of a graded shard or core,
 * and reads Fulgurum devices when used on them.
 */
public class CrystalLoupeItem extends Item {
    public CrystalLoupeItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack loupe = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        boolean shard = other.is(FulgurumItems.REACTION_SHARD.get());
        boolean core = other.is(FulgurumItems.TEMPERED_CORE.get());
        if (!shard && !core) return super.use(level, player, hand);
        if (!level.isClientSide()) {
            if (shard && !ShardGradeHelper.hasGrade(other)) {
                String grade = ShardGradeHelper.roll(level, ShardGradeHelper.ROD_CATCH);
                ShardGradeHelper.setGrade(other, grade);
                loupe.hurtAndBreak(1, player, hand.asEquipmentSlot());
                player.sendOverlayMessage(Component.translatable("message.fulgurum.loupe_graded",
                    Component.translatable("grade.fulgurum." + grade), ShardGradeHelper.purity(grade)));
            } else {
                String grade = ShardGradeHelper.getGrade(other);
                MutableComponent msg = Component.translatable("message.fulgurum.loupe_read",
                    Component.translatable("grade.fulgurum." + grade), ShardGradeHelper.purity(grade));
                if (core) {
                    msg = msg.append(" ").append(Component.translatable("tooltip.fulgurum.core_stability",
                        ShardGradeHelper.coreStability(grade)));
                }
                player.sendOverlayMessage(msg);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Reports what a device holds. Returns false when the block has nothing for the loupe to read. */
    public static boolean inspect(BlockEntity be, Player player) {
        List<Component> lines = new ArrayList<>();
        if (be instanceof CatcherSpireBlockEntity spire) {
            for (int g = 2; g >= 0; g--) {
                String id = ShardGradeHelper.ORDER.get(g);
                int n = spire.storedOfGrade(id);
                if (n > 0) lines.add(Component.translatable("jade.fulgurum.tray_grade", Component.translatable("grade.fulgurum." + id), n));
            }
            if (lines.isEmpty()) lines.add(Component.translatable("message.fulgurum.spire_empty"));
        } else if (be instanceof JadeInfo info) {
            info.jadeLines(lines::add);
        }
        if (lines.isEmpty()) return false;
        MutableComponent msg = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) msg.append(", ");
            msg.append(lines.get(i));
        }
        player.sendOverlayMessage(msg);
        return true;
    }
}
