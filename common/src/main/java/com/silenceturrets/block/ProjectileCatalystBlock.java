package com.silenceturrets.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * PvZ Torchwood-inspired 3D Elemental Catalyst Pillar block!
 * Its upper flame/crystal core (y=6..14) has NO solid collision so horizontal turret projectiles
 * fly straight through the glowing core and transform mid-flight:
 * - BLAZE: x1.45 DMG + ignite + flame splash (or converts ice bolts into scalding Steam Bolts!)
 * - SOUL:  x1.75 DMG + Soul Burning + armor-piercing blue-fire burst
 * - VOLT:  x1.25 DMG + +2 Lightning Chain bounces + Paralysis
 * - FROST: x1.20 DMG + Freeze + Hypothermia + Slowness II
 */
public class ProjectileCatalystBlock extends Block {
    public enum Kind {
        BLAZE(1, ParticleTypes.FLAME, 14),
        SOUL(2, ParticleTypes.SOUL_FIRE_FLAME, 12),
        VOLT(4, ParticleTypes.ELECTRIC_SPARK, 13),
        FROST(8, ParticleTypes.SNOWFLAKE, 11);

        private final int bitMask;
        private final ParticleOptions ambientParticle;
        private final int lightLevel;

        Kind(int bitMask, ParticleOptions ambientParticle, int lightLevel) {
            this.bitMask = bitMask;
            this.ambientParticle = ambientParticle;
            this.lightLevel = lightLevel;
        }

        public int bitMask() {
            return bitMask;
        }

        public ParticleOptions ambientParticle() {
            return ambientParticle;
        }

        public int lightLevel() {
            return lightLevel;
        }
    }

    private static final VoxelShape OUTLINE_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);
    // Lower pedestal only — lets turret shots at y=0.45..0.90 pass directly through the glowing upper core!
    private static final VoxelShape COLLISION_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 6.0, 13.0);

    private final Kind kind;

    public ProjectileCatalystBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.36;
            double y = pos.getY() + 0.62 + random.nextDouble() * 0.30;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.36;
            double vy = kind == Kind.FROST ? 0.015 : 0.035;
            level.addParticle(kind.ambientParticle(), x, y, z, 0.0, vy, 0.0);
        }
    }
}
