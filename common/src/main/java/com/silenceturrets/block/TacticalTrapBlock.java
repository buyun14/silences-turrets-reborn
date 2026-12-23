package com.silenceturrets.block;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.turret.combat.TempZeroGravity;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * PvZ Potato Mine & CoC Spring Trap inspired Ground Tactical Traps!
 * - LANDMINE: arms after 6s (ARMED=true); first hostile triggers a 3.5-block craterless 32 DMG blast!
 * - SPRING_PAD: flings hostiles violently along FACING + upward (+1.08 Y) off cliffs / into killboxes, 8s recharge!
 */
public class TacticalTrapBlock extends Block {
    public enum Kind {
        LANDMINE,
        SPRING_PAD
    }

    public static final BooleanProperty ARMED = BooleanProperty.create("armed");
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0);

    private final Kind kind;

    public TacticalTrapBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(ARMED, kind == Kind.SPRING_PAD)
                .setValue(FACING, Direction.NORTH));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ARMED, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(ARMED, kind == Kind.SPRING_PAD)
                .setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && kind == Kind.LANDMINE && !state.getValue(ARMED)) {
            level.scheduleTick(pos, this, 120); // 6s arming time (PvZ Potato Mine tension!)
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ARMED)) {
            level.setBlock(pos, state.setValue(ARMED, true), 3);
            level.sendParticles(kind == Kind.LANDMINE ? ParticleTypes.FLAME : ParticleTypes.CLOUD,
                    pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.04);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.55F, 1.45F);
            }
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier applier, boolean isPrecise) {
        if (!(level instanceof ServerLevel serverLevel) || !state.getValue(ARMED)) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || !(living instanceof Enemy)
                || living instanceof BaseTurretEntity || living instanceof Player || !living.isAlive()) {
            return;
        }

        if (kind == Kind.LANDMINE) {
            serverLevel.removeBlock(pos, false);
            AABB blast = new AABB(pos).inflate(3.5);
            for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
                if (mob.isAlive() && mob instanceof Enemy && !(mob instanceof BaseTurretEntity)) {
                    mob.setInvulnerableTime(0);
                    if (mob.hurtServer(serverLevel, serverLevel.damageSources().explosion(null, null), 32.0F)) {
                        com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(serverLevel, mob);
                    }
                    if (mob.isAlive()) {
                        mob.setInvulnerableTime(0);
                        mob.push(0.0, 0.55, 0.0);
                        mob.needsSync = true;
                    }
                }
            }
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    1, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    22, 1.2, 0.5, 1.2, 0.12);
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.1F, 0.95F);
            }
        } else {
            // Directional Spring Trap Pad: catapult hostiles violently along FACING + upward!
            Direction dir = state.getValue(FACING);
            serverLevel.setBlock(pos, state.setValue(ARMED, false), 3);
            serverLevel.scheduleTick(pos, this, 160); // 8s spring recharge
            AABB launchBox = new AABB(pos).inflate(1.1);
            for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, launchBox)) {
                if (mob.isAlive() && mob instanceof Enemy && !(mob instanceof BaseTurretEntity)) {
                    TempZeroGravity.apply(serverLevel, mob, 8);
                    com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(serverLevel, mob);
                    mob.setDeltaMovement(dir.getStepX() * 1.55, 1.08, dir.getStepZ() * 1.55);
                    mob.needsSync = true;
                }
            }
            serverLevel.sendParticles(ParticleTypes.GUST, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                    4, 0.3, 0.2, 0.3, 0.08);
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9F, 1.35F);
            }
        }
    }
}
