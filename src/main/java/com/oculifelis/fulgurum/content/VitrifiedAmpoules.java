package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.entity.AmpouleEntity;
import com.oculifelis.fulgurum.registry.FulgurumEntities;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Dispenser support for Vitrified Ampoules (week 07); the dispenser_throwable rule turns it off. */
public final class VitrifiedAmpoules {
    private VitrifiedAmpoules() {}

    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(FulgurumContent.VITRIFIED_AMPOULE.get(), new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                if (!Rules.AMPOULE_RULES.b("dispenser_throwable", true)) return super.execute(source, stack);
                Direction facing = source.state().getValue(DispenserBlock.FACING);
                Position at = DispenserBlock.getDispensePosition(source);
                AmpouleEntity ampoule = new AmpouleEntity(FulgurumEntities.AMPOULE.get(), source.level());
                ampoule.setItem(stack.copyWithCount(1));
                ampoule.dispensed = true;
                ampoule.setPos(at.x(), at.y(), at.z());
                ampoule.shoot(facing.getStepX(), facing.getStepY() + 0.1F, facing.getStepZ(), 1.1F, 6.0F);
                source.level().addFreshEntity(ampoule);
                stack.shrink(1);
                return stack;
            }
        }));
    }
}
