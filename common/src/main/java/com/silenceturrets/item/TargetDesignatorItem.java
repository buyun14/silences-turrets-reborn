package com.silenceturrets.item;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.raid.LaserDesignatorTracker;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.List;
import java.util.Optional;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Phase 4 Tactical Laser Target Designator:
 * - Right-click (up to 36 blocks away!) to laser-mark a hostile enemy for 6s:
 *   forces all friendly turrets within 24 blocks to prioritize it with +20% focus damage (Frailty II)
 *   and a shimmering vertical laser sky-pillar!
 * - Right-click a Clockwork Barracks to bind it, then right-click any ground block within 24 blocks
 *   to remotely relocate its Clockwork Knight rally point!
 */
public class TargetDesignatorItem extends Item {
    private static final double LASER_RANGE = 36.0;

    public TargetDesignatorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (target instanceof BaseTurretEntity turret && !turret.getDefinition().hostile()
                && TurretDefinitions.BEHAVIOR_CLOCKWORK_BARRACKS.equals(turret.getDefinition().attackBehaviorId())) {
            LaserDesignatorTracker.bindBarracks(player, turret);
            player.displayClientMessage(Component.translatable("message.silence_turrets.designator_barracks_bound"), true);
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, turret.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.85F, 1.35F);
            }
            return InteractionResult.SUCCESS;
        }
        if (isValidLaserTarget(target)) {
            applyLaserMark(serverLevel, player, target);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(LASER_RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 effectiveEnd = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

        LivingEntity aimedEnemy = findAimedTarget(serverLevel, player, eye, effectiveEnd);
        if (aimedEnemy != null) {
            applyLaserMark(serverLevel, player, aimedEnemy);
            return InteractionResultHolder.consume(stack);
        }

        // If looking at a block and a Clockwork Barracks is bound, relocate its rally point remotely!
        BaseTurretEntity boundBarracks = LaserDesignatorTracker.getBoundBarracks(serverLevel, player);
        if (boundBarracks != null && blockHit.getType() == HitResult.Type.BLOCK
                && blockHit.getLocation().distanceToSqr(boundBarracks.position()) <= 26.0 * 26.0) {
            BlockPos rally = blockHit.getBlockPos().above();
            boundBarracks.setBarracksRallyPos(rally);
            for (com.silenceturrets.turret.entity.ClockworkGuardEntity guard : serverLevel.getEntitiesOfClass(
                    com.silenceturrets.turret.entity.ClockworkGuardEntity.class, boundBarracks.getBoundingBox().inflate(28.0))) {
                if (boundBarracks.getUUID().equals(guard.getOwnerTurretUuid())) {
                    guard.setRallyPos(rally);
                }
            }
            spawnBeam(serverLevel, eye.add(look.scale(0.8)), Vec3.atCenterOf(rally), false);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, rally.getX() + 0.5, rally.getY() + 0.6, rally.getZ() + 0.5,
                    12, 0.35, 0.4, 0.35, 0.04);
            player.displayClientMessage(Component.translatable("message.silence_turrets.barracks_rally_set",
                    rally.getX(), rally.getY(), rally.getZ()), true);
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, rally, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.85F, 1.4F);
            }
            return InteractionResultHolder.consume(stack);
        }

        player.displayClientMessage(Component.translatable("message.silence_turrets.designator_no_target"), true);
        return InteractionResultHolder.pass(stack);
    }

    private void applyLaserMark(ServerLevel level, Player player, LivingEntity target) {
        LaserDesignatorTracker.designate(level, target, 120);
        spawnBeam(level, player.getEyePosition().add(player.getLookAngle().scale(0.8)), target.getBoundingBox().getCenter(), true);
        player.getCooldowns().addCooldown(this, 15);
        player.displayClientMessage(Component.translatable("message.silence_turrets.designator_locked", target.getDisplayName()), true);
    }

    @Nullable
    private static LivingEntity findAimedTarget(ServerLevel level, Player player, Vec3 start, Vec3 end) {
        AABB search = new AABB(start, end).inflate(1.5);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != player && isValidLaserTarget(e));
        LivingEntity best = null;
        double bestDistSq = start.distanceToSqr(end);
        for (LivingEntity cand : candidates) {
            AABB box = cand.getBoundingBox().inflate(0.65);
            Optional<Vec3> hit = box.clip(start, end);
            if (hit.isPresent()) {
                double d2 = start.distanceToSqr(hit.get());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    best = cand;
                }
            }
        }
        return best;
    }

    private static boolean isValidLaserTarget(LivingEntity entity) {
        if (!entity.isAlive() || entity instanceof Player) {
            return false;
        }
        if (entity instanceof BaseTurretEntity t) {
            return t.getDefinition().hostile() || t.getDefinition().trainingDummy();
        }
        return entity instanceof Enemy;
    }

    private static void spawnBeam(ServerLevel level, Vec3 from, Vec3 to, boolean redMode) {
        double len = from.distanceTo(to);
        int steps = Math.min(36, Math.max(8, (int) (len * 1.5)));
        for (int i = 1; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(redMode ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                    p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.silence_turrets.target_designator.1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.silence_turrets.target_designator.2").withStyle(ChatFormatting.AQUA));
    }
}
