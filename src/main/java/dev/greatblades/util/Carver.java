package dev.greatblades.util;

import dev.greatblades.Config;
import dev.greatblades.ability.Ctx;
import dev.greatblades.fx.Vfx;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/**
 * Real block destruction for one move. Never touches unbreakable blocks, anything with a block entity
 * (chests, furnaces, spawners...), fluids, or blocks harder than the blade can cut.
 * Each move has a block budget so huge cuts stay smooth.
 */
public final class Carver {

    /** Blocks broken with the full break effect (sound + particles) per server tick, the rest break quietly. */
    private static final int LOUD_PER_TICK = 10;
    private static int loudThisTick;
    private static int debrisThisTick;

    private final Ctx c;
    private final float maxHardness;
    private int budget;
    private int broken;

    public Carver(Ctx c) {
        this(c, c.cutHardness());
    }

    public Carver(Ctx c, float maxHardness) {
        this.c = c;
        this.maxHardness = maxHardness;
        this.budget = Config.get().destruction ? Config.get().maxBlocksPerMove : 0;
    }

    public static void tick() {
        loudThisTick = 0;
        debrisThisTick = 0;
    }

    public int broken() {
        return broken;
    }

    /** True if this blade could cut the block at {@code pos}. */
    public boolean cuttable(BlockPos pos, BlockState state) {
        if (state.isAir()) return false;
        if (state.hasBlockEntity()) return false;
        if (!state.getFluidState().isEmpty()) return false;
        if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.BARRIER)) return false;
        float h = state.getHardness(c.w(), pos);
        return h >= 0 && h <= maxHardness;
    }

    /** True if the block is solid and the blade can NOT cut it (a wall that stops slashes). */
    public boolean blocks(BlockPos pos) {
        BlockState state = c.w().getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getCollisionShape(c.w(), pos).isEmpty()) return false;
        return !cuttable(pos, state);
    }

    /** Cuts the block. Returns true if it was broken. */
    public boolean cut(BlockPos pos) {
        return cut(pos, 0, null);
    }

    /**
     * Cuts the block, and sometimes throws a chunk of it as flying debris.
     * {@code debrisChance} 0..1, {@code fling} = direction + speed of the debris (null = straight up).
     */
    public boolean cut(BlockPos pos, double debrisChance, Vec3d fling) {
        if (budget <= 0) return false;
        BlockState state = c.w().getBlockState(pos);
        if (!cuttable(pos, state)) return false;
        boolean drop = Config.get().dropBrokenBlocks;
        boolean ok;
        if (loudThisTick < LOUD_PER_TICK) {
            loudThisTick++;
            ok = c.w().breakBlock(pos, drop, c.p());
        } else {
            if (drop) Block.dropStacks(state, c.w(), pos, null, c.p(), c.stack());
            ok = c.w().setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            if (ok) Fx.p(c.w(), Fx.block(state), Vec3d.ofCenter(pos), 4, 0.3, 0.05);
        }
        if (!ok) return false;
        budget--;
        broken++;
        if (debrisChance > 0 && debrisThisTick < 14 && Fx.random().nextDouble() < debrisChance) {
            debrisThisTick++;
            debris(Vec3d.ofCenter(pos), state, fling);
        }
        return true;
    }

    /** A chunk of the broken block flies off, spinning, then disappears. */
    public void debris(Vec3d at, BlockState state, Vec3d fling) {
        float scale = (float) Fx.rand(0.35, 0.7);
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), at, state, scale, 30);
        if (d == null) return;
        Vec3d v = fling != null ? fling : new Vec3d(0, 0.6, 0);
        final Vec3d[] vel = {v.add(Fx.rand(-0.15, 0.15), Fx.rand(0.25, 0.55), Fx.rand(-0.15, 0.15))};
        final Vec3d[] pos = {at};
        final float spinX = (float) Fx.rand(-0.5, 0.5), spinZ = (float) Fx.rand(-0.5, 0.5);
        Scheduler.repeat(null, 26, age -> {
            if (d.isRemoved()) return;
            vel[0] = new Vec3d(vel[0].x * 0.96, vel[0].y - 0.06, vel[0].z * 0.96);
            pos[0] = pos[0].add(vel[0]);
            Vfx.moveTo(d, pos[0]);
            if (age % 2 == 0) {
                float s = age > 18 ? scale * (26 - age) / 8f : scale;
                Vfx.blockTo(d, Math.max(0.02f, s), new Quaternionf().rotationXYZ(spinX * age, 0.2f * age, spinZ * age), 2);
            }
        });
    }
}
