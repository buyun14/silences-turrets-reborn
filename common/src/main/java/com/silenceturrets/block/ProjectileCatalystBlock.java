package com.silenceturrets.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.block.entity.CatalystFieldBlockEntity;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.util.TacticalNotice;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 3D Adaptive Elemental Catalyst Field Projector (MC 1.21.1 port).
 */
public class ProjectileCatalystBlock extends BaseEntityBlock {
    public static final BooleanProperty DOME_ONLY = BooleanProperty.create("dome_only");

    public enum Kind {
        BLAZE(1, ParticleTypes.FLAME, 14, 0xFF8C24),
        SOUL(2, ParticleTypes.SOUL_FIRE_FLAME, 12, 0x32E4FF),
        VOLT(4, ParticleTypes.ELECTRIC_SPARK, 13, 0xC678FF),
        FROST(8, ParticleTypes.SNOWFLAKE, 11, 0x74E2FF);

        private final int bitMask;
        private final ParticleOptions ambientParticle;
        private final int lightLevel;
        private final int rgbColor;

        Kind(int bitMask, ParticleOptions ambientParticle, int lightLevel, int rgbColor) {
            this.bitMask = bitMask;
            this.ambientParticle = ambientParticle;
            this.lightLevel = lightLevel;
            this.rgbColor = rgbColor;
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

        public int rgbColor() {
            return rgbColor;
        }
    }

    public static final MapCodec<ProjectileCatalystBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.xmap(Kind::valueOf, Kind::name).fieldOf("kind").forGetter(ProjectileCatalystBlock::kind),
            propertiesCodec()
    ).apply(instance, ProjectileCatalystBlock::new));

    private static final VoxelShape OUTLINE_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);
    private static final VoxelShape COLLISION_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 6.0, 13.0);

    private final Kind kind;

    public ProjectileCatalystBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(DOME_ONLY, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DOME_ONLY);
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatalystFieldBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModContent.CATALYST_FIELD_BE.get(), CatalystFieldBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            boolean nextDomeOnly = !state.getValue(DOME_ONLY);
            level.setBlock(pos, state.setValue(DOME_ONLY, nextDomeOnly), Block.UPDATE_ALL);
            List<BlockPos> partners = CatalystFieldManager.getLinkedPartners(level, pos, kind);
            if (nextDomeOnly) {
                TacticalNotice.send(sp, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.catalyst_mode_dome",
                                String.format("%.1f", CatalystFieldManager.DOME_RADIUS)));
            } else if (!partners.isEmpty()) {
                TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.catalyst_mode_curtain", partners.size()));
            } else {
                TacticalNotice.send(sp, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.catalyst_mode_auto_dome",
                                String.format("%.1f", CatalystFieldManager.DOME_RADIUS)));
            }
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, nextDomeOnly ? 0.9F : 1.3F);
        }
        return InteractionResult.SUCCESS;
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
