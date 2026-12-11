package com.oculifelis.fulgurum.content;

import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.data.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * Week 06: Cairn Lenses. Each file in {@code data/<ns>/fulgurum/cairn_lenses/} names one lens item and how it reshapes a
 * Warding Cairn's field: a corridor out of one face, or a smaller sphere with a stronger rule.
 */
public final class CairnLenses {
    private CairnLenses() {}

    public static final int MAX_CORRIDOR_LENGTH = 32;

    /** One lens entry. Shape is "corridor" or "sphere". */
    public record Lens(Identifier item, String shape, double radiusMultiplier, double lengthMultiplier,
                       double halfWidth, int potencyBonus, double potencyStep) {
        public boolean corridor() {
            return "corridor".equals(shape);
        }
    }

    private static Lens parse(JsonObject o) {
        String item = Rules.s(o, "item", "");
        if (item.isEmpty()) return null;
        return new Lens(Identifier.parse(item), Rules.s(o, "shape", "sphere"),
            Math.max(0.0, Rules.d(o, "radius_multiplier", 1.0)),
            Math.max(0.0, Rules.d(o, "corridor_length_multiplier", 2.25)),
            Math.max(0.5, Rules.d(o, "corridor_half_width", 1.5)),
            (int) Math.round(Rules.d(o, "potency_bonus", 0)),
            Math.max(0.0, Rules.d(o, "potency_step", 0.5)));
    }

    /** The lens entry for an item id, or null when no lens file names it. */
    public static Lens forItem(Identifier id) {
        if (id == null) return null;
        for (Map.Entry<Identifier, JsonObject> e : Rules.CAIRN_LENSES.entries().entrySet()) {
            Lens lens = parse(e.getValue());
            if (lens != null && lens.item().equals(id)) return lens;
        }
        return null;
    }

    public static Lens forStack(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return forItem(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static ItemStack stackOf(Identifier id) {
        Item item = BuiltInRegistries.ITEM.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Corridor length in blocks for a cairn of the given radius, capped so cairn lookups stay cheap. */
    public static int corridorLength(Lens lens, int radius) {
        return Math.min(MAX_CORRIDOR_LENGTH, (int) Math.round(radius * lens.lengthMultiplier()));
    }

    /** The corridor box: starts at the mounted face and runs out from it, a square of twice the half width across. */
    public static AABB corridorBox(BlockPos cairn, Direction face, Lens lens, int radius) {
        return corridorBoxOfLength(cairn, face, lens, corridorLength(lens, radius));
    }

    /** The corridor box for a beam of a given length in blocks. */
    public static AABB corridorBoxOfLength(BlockPos cairn, Direction face, Lens lens, int len) {
        Vec3 c = Vec3.atCenterOf(cairn);
        double hw = lens.halfWidth();
        Vec3 n = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        Vec3 start = c.add(n.scale(0.5));
        Vec3 end = c.add(n.scale(0.5 + len));
        double ax = face.getAxis() == Direction.Axis.X ? 0 : hw;
        double ay = face.getAxis() == Direction.Axis.Y ? 0 : hw;
        double az = face.getAxis() == Direction.Axis.Z ? 0 : hw;
        return new AABB(Math.min(start.x, end.x) - ax, Math.min(start.y, end.y) - ay, Math.min(start.z, end.z) - az,
            Math.max(start.x, end.x) + ax, Math.max(start.y, end.y) + ay, Math.max(start.z, end.z) + az);
    }

    /** A quick particle outline of the new field: the corridor box edges or a ring at the cairn's height. */
    public static void outline(ServerLevel level, BlockPos cairn, Direction face, Lens lens, int radius) {
        if (lens.corridor()) {
            AABB box = corridorBox(cairn, face, lens, radius);
            double[] xs = {box.minX, box.maxX};
            double[] ys = {box.minY, box.maxY};
            double[] zs = {box.minZ, box.maxZ};
            for (double y : ys) for (double z : zs) line(level, new Vec3(box.minX, y, z), new Vec3(box.maxX, y, z));
            for (double x : xs) for (double z : zs) line(level, new Vec3(x, box.minY, z), new Vec3(x, box.maxY, z));
            for (double x : xs) for (double y : ys) line(level, new Vec3(x, y, box.minZ), new Vec3(x, y, box.maxZ));
        } else {
            Vec3 c = Vec3.atCenterOf(cairn);
            int steps = Math.max(12, radius * 8);
            for (int i = 0; i < steps; i++) {
                double a = Math.PI * 2 * i / steps;
                level.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius,
                    1, 0, 0, 0, 0);
            }
        }
    }

    private static void line(ServerLevel level, Vec3 a, Vec3 b) {
        int steps = Math.max(1, (int) Math.ceil(a.distanceTo(b)));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}
