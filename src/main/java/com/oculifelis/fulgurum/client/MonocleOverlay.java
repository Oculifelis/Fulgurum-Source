package com.oculifelis.fulgurum.client;

import com.fundamentum.damage.Elements;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementRef;
import com.oculifelis.fulgurum.content.AssayingMonocles;
import com.oculifelis.fulgurum.data.Rules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Draws the Assaying Monocle readout just right of the crosshair: up to three aura pips in their element colours, then up
 * to three affinity chevrons (up for a resistance or immunity, down for a weakness). Nothing shows unless the server says
 * the creature under the crosshair can be inspected.
 */
public final class MonocleOverlay {
    private static final int MAX = 3;

    private MonocleOverlay() {}

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gui.hud.isHidden()) return;
        if (!AssayingMonocles.hasMonocleEquipped(mc.player)) return;
        AssayingMonocles.Sight sight = mc.player.getData(AssayingMonocles.SIGHT);
        if (sight.entity() < 0) return;
        Entity e = mc.level.getEntity(sight.entity());
        if (!(e instanceof LivingEntity target) || !target.isAlive()) return;
        int x = g.guiWidth() / 2 + 9;
        int y = g.guiHeight() / 2 - 3;
        if (Rules.MONOCLE_DISPLAY.b("show_aura_pips", true)) {
            int n = 0;
            for (ElementAuras.Aura aura : ElementAuras.get(target)) {
                if (n++ >= MAX) break;
                int color = colorOf(aura.element());
                g.fill(x, y, x + 7, y + 7, 0xC0101010);
                g.fill(x + 1, y + 1, x + 6, y + 6, 0xFF000000 | color);
                g.fill(x + 1, y + 1, x + 3, y + 2, 0x80FFFFFF);
                x += 8;
            }
        }
        if (Rules.MONOCLE_DISPLAY.b("show_affinity_chevrons", true)) {
            int n = 0;
            List<String> aff = sight.affinities();
            for (String a : aff) {
                if (n >= MAX) break;
                int bar = a.lastIndexOf('|');
                if (bar < 0) continue;
                String ref = a.substring(0, bar);
                String val = a.substring(bar + 1);
                boolean resist;
                if ("immune".equals(val)) {
                    resist = true;
                } else {
                    try {
                        float f = Float.parseFloat(val);
                        if (f == 0) continue;
                        resist = f > 0;
                    } catch (NumberFormatException ex) {
                        continue;
                    }
                }
                n++;
                int color = 0xFF000000 | colorOf(ElementRef.parse(ref));
                g.text(mc.font, Component.literal(resist ? "▲" : "▼"), x + 1, y, color, true);
                x += 8;
            }
        }
    }

    private static int colorOf(ElementRef ref) {
        try {
            Elements.Element el = ref.element();
            int c = el == null ? -1 : el.color();
            return c < 0 ? 0xFFFFFF : c & 0xFFFFFF;
        } catch (RuntimeException ex) {
            return 0xFFFFFF;
        }
    }
}
