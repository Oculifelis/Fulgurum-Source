package com.oculifelis.fulgurum.mechanic;

import com.fundamentum.curios.Slots;
import com.fundamentum.thrown.ThrownWeapons;
import com.oculifelis.fulgurum.Fulgurum;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** The worn Refraction Monocle adds throw speed (Fundamentum's thrown_speed attribute). Runs only when a slot changes; the modifier is saved with the player. */
public final class MonocleHandler {
    public static final Identifier SPEED_ID = Fulgurum.id("refraction_monocle_speed");
    public static final double SPEED_BONUS = 0.15;

    private MonocleHandler() {}

    public static void init() {
        Slots.onChange(MonocleHandler::update);
    }

    private static void update(LivingEntity entity) {
        if (entity.level().isClientSide()) return;
        AttributeInstance speed = entity.getAttribute(ThrownWeapons.SPEED);
        if (speed == null) return;
        boolean worn = Assay.wearsMonocle(entity);
        boolean has = speed.hasModifier(SPEED_ID);
        if (worn && !has) {
            speed.addPermanentModifier(new AttributeModifier(SPEED_ID, SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (!worn && has) {
            speed.removeModifier(SPEED_ID);
        }
    }
}
