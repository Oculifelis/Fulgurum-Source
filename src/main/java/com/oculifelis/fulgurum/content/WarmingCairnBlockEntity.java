package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Burns a Hearth Shard to keep the ground around it warm: snow melts, ice turns back to water, and players and passive
 * mobs nearby stop freezing. Packed and blue ice are left alone. Columns are swept nearest first, a few per sweep.
 */
public class WarmingCairnBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private int burnTicks;
    private final double[] decayCarry = {0.0};
    private String loadedGrade = "";
    private int cursor;
    private List<int[]> columns;
    private int columnsRadius = -1;

    public WarmingCairnBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.WARMING_CAIRN_BE.get(), pos, state);
    }

    public int burnTicks() {
        return burnTicks;
    }

    public String loadedGrade() {
        return loadedGrade;
    }

    public boolean lit() {
        return burnTicks > 0;
    }

    /** Burns one fuel item when the cairn has room for it. Returns false when it was refused. */
    public boolean fuel(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Warming.fuelTag())) return false;
        if (burnTicks >= Rules.WARMING.i("base_burn_ticks", 18000)) return false;
        burnTicks += Warming.burnFor(stack);
        loadedGrade = ShardGradeHelper.getGrade(stack);
        stack.shrink(1);
        updateLit();
        sync();
        if (level instanceof net.minecraft.server.level.ServerLevel sl) {
            int base = Math.max(1, Rules.WARMING.i("base_burn_ticks", 18000));
            FulgurumLinks.cairnWarmed(sl, worldPosition, Math.max(1, Math.min(4, (int) Math.ceil(4.0 * burnTicks / base))));
        }
        return true;
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !stack.is(Warming.fuelTag())) return InteractionResult.PASS;
        if (level == null || level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack fuel = player.getAbilities().instabuild ? stack.copyWithCount(1) : stack;
        if (!fuel(fuel)) return InteractionResult.FAIL;
        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (level == null || burnTicks <= 0) return;
        // Week 24: a Basalt Pedestal underneath slows the burn; the sweep keeps its own pace.
        burnTicks = Math.max(0, burnTicks - CoreStabilizers.due(level, worldPosition, decayCarry));
        if (burnTicks == 0) {
            loadedGrade = "";
            updateLit();
            sync();
            return;
        }
        int interval = Math.max(1, Rules.WARMING.i("sweep_interval_ticks", 40));
        long now = level.getGameTime();
        if (now % interval == 0) sweep();
        if (now % 200 == 0) setChanged();
    }

    /** Thaws the next batch of columns, nearest first, and warms the creatures in range. */
    public void sweep() {
        if (level == null) return;
        int radius = Rules.WARMING.i("thaw_radius", 10);
        if (columns == null || columnsRadius != radius) {
            columns = columns(radius);
            columnsRadius = radius;
            cursor = Math.floorMod(cursor, columns.size());
        }
        int dy = Rules.WARMING.i("vertical_range", 4);
        int n = Math.min(columns.size(), Math.max(1, Rules.WARMING.i("columns_per_sweep", 16)));
        for (int k = 0; k < n; k++) {
            int[] c = columns.get(cursor);
            cursor = (cursor + 1) % columns.size();
            for (int y = -dy; y <= dy; y++) {
                BlockPos p = worldPosition.offset(c[0], y, c[1]);
                if (!level.isLoaded(p)) continue;
                BlockState thawed = Warming.thawed(level.getBlockState(p));
                if (thawed != null) level.setBlock(p, thawed, Block.UPDATE_ALL);
            }
        }
        if (Rules.WARMING.b("clears_entity_freeze", true)) {
            AABB box = new AABB(worldPosition).inflate(radius, dy, radius);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, WarmingCairnBlockEntity::warms)) {
                if (e.getTicksFrozen() > 0) e.setTicksFrozen(0);
            }
        }
    }

    private static boolean warms(LivingEntity e) {
        if (e instanceof Player) return true;
        return e.getType() != net.minecraft.world.entity.EntityTypes.SNOW_GOLEM && e.getType().getCategory().isFriendly();
    }

    private static List<int[]> columns(int radius) {
        List<int[]> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radius * radius) out.add(new int[]{x, z});
            }
        }
        out.sort(Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
        return out;
    }

    private void updateLit() {
        if (level == null) return;
        BlockState state = getBlockState();
        if (state.hasProperty(WarmingCairnBlock.LIT) && state.getValue(WarmingCairnBlock.LIT) != lit()) {
            level.setBlock(worldPosition, state.setValue(WarmingCairnBlock.LIT, lit()), Block.UPDATE_ALL);
        }
    }

    @Override
    public int comparator() {
        int base = Rules.WARMING.i("base_burn_ticks", 18000);
        return burnTicks <= 0 ? 0 : Math.max(1, (int) Math.ceil(15.0 * burnTicks / Math.max(1, base * 1.5)));
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        out.accept(Component.translatable(lit() ? "jade.fulgurum.cairn_warming" : "jade.fulgurum.cairn_cold"));
        if (lit()) {
            out.accept(Component.translatable("jade.fulgurum.cairn_grade", Component.translatable("grade.fulgurum." + loadedGrade)));
            int secs = burnTicks / 20;
            out.accept(Component.translatable("jade.fulgurum.cairn_fuel", secs / 60, String.format("%02d", secs % 60)));
        }
        out.accept(Component.translatable("jade.fulgurum.cairn_radius", Rules.WARMING.i("thaw_radius", 10)));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("burn_ticks", burnTicks);
        out.putString("loaded_grade", loadedGrade);
        out.putInt("cursor", cursor);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        burnTicks = in.getIntOr("burn_ticks", 0);
        loadedGrade = in.getStringOr("loaded_grade", "");
        cursor = in.getIntOr("cursor", 0);
        columns = null;
    }
}
