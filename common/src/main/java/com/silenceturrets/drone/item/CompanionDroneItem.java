package com.silenceturrets.drone.item;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.CompanionDroneManager;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.DroneLoadoutData;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.util.TacticalNotice;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;

/**
 * Portable Companion Drone deployment item (zero external mod dependency):
 * - Right-Click: deploys this drone (or a 3-unit Swarm Pod!) around the player, preserving chips & order.
 * - Shift + Right-Click: recalls all active drones of this type back into inventory.
 * - Damaged drones (durability depleted) cannot deploy until repaired at the Armory & Logistics Bench!
 */
public class CompanionDroneItem extends Item {
    private final DroneDefinition definition;

    public CompanionDroneItem(DroneDefinition definition, Properties properties) {
        super(properties.stacksTo(1).durability(120));
        this.definition = definition;
    }

    public DroneDefinition getDefinition() {
        return definition;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        // Shift + Right-Click recalls all deployed drones of this archetype
        if (player.isShiftKeyDown()) {
            int recalled = CompanionDroneManager.recallAllForOwner(sp, definition.id());
            if (recalled > 0) {
                TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.drone_recalled_count", recalled));
            } else {
                TacticalNotice.send(sp, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.drone_none_active"));
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        // Broken drone requires quick repair at Armory & Logistics Bench
        if (stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1) {
            TacticalNotice.send(sp, TacticalNotice.Kind.DENY,
                    Component.translatable("message.silence_turrets.drone_needs_repair"));
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        // Active pod cap check (default 3 pods per player)
        int maxPods = CompanionDroneManager.DEFAULT_MAX_PODS_PER_PLAYER;
        int currentPods = CompanionDroneManager.countActivePods(sp.getUUID());
        if (currentPods >= maxPods) {
            TacticalNotice.send(sp, TacticalNotice.Kind.WARN,
                    Component.translatable("message.silence_turrets.drone_cap_reached", currentPods, maxPods));
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (ModContent.COMPANION_DRONE_ENTITY == null) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        DroneLoadoutData loadout = ModContent.DATA_DRONE_LOADOUT != null
                ? stack.get(ModContent.DATA_DRONE_LOADOUT.get())
                : null;
        float hpRatio = stack.isDamageableItem()
                ? 1.0F - (stack.getDamageValue() / (float) Math.max(1, stack.getMaxDamage()))
                : 1.0F;
        var deployed = new java.util.ArrayList<CompanionDroneEntity>();
        UUID podId = UUID.randomUUID();
        int count = Math.max(1, definition.swarmCount());
        for (int i = 0; i < count; i++) {
            CompanionDroneEntity drone = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), serverLevel);
            double ang = (i / (double) count) * Math.PI * 2.0;
            double sx = player.getX() + Math.cos(ang) * 1.3;
            double sy = player.getY() + definition.orbitHeight();
            double sz = player.getZ() + Math.sin(ang) * 1.3;
            drone.setPos(sx, sy, sz);
            drone.configure(definition, sp.getUUID(), podId, i, loadout, hpRatio);
            deployed.add(drone);
            if (!serverLevel.addFreshEntity(drone) || drone.isRemoved()) {
                for (var member : deployed) {
                    CompanionDroneManager.unregisterDrone(sp.getUUID(), podId, member.getUUID());
                    member.markRecalling();
                    member.discard();
                }
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            com.silenceturrets.drone.DroneFleet.track(serverLevel, drone);
            serverLevel.sendParticles(ParticleTypes.END_ROD, sx, sy + 0.25, sz, 6, 0.2, 0.2, 0.2, 0.03);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.drone_deployed",
                        Component.translatable(definition.translationKey()),
                        CompanionDroneManager.countActivePods(sp.getUUID()), maxPods));
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.55F, 1.55F);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                java.util.List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(definition.role().translationKey())
                .withColor(definition.role().accentColor()));
        tooltip.add(Component.translatable(definition.descriptionKey()).withStyle(ChatFormatting.GRAY));
        if (definition.baseDamage() > 0.0) {
            tooltip.add(Component.translatable("tooltip.silence_turrets.drone.stats",
                    String.format("%.0f", definition.maxHealth()),
                    String.format("%.1f", definition.baseDamage()),
                    String.format("%.0f", definition.range())).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.silence_turrets.drone.stats_util",
                    String.format("%.0f", definition.maxHealth()),
                    String.format("%.0f", definition.range())).withStyle(ChatFormatting.AQUA));
        }
        if (ModContent.DATA_DRONE_LOADOUT != null) {
            DroneLoadoutData loadout = stack.get(ModContent.DATA_DRONE_LOADOUT.get());
            if (loadout != null && loadout.installedChipCount() > 0) {
                tooltip.add(Component.translatable("tooltip.silence_turrets.drone.saved_chips",
                        loadout.installedChipCount()).withStyle(ChatFormatting.GOLD));
            }
            if (loadout != null && loadout.cargoUsedSlots() > 0) {
                tooltip.add(Component.translatable("tooltip.silence_turrets.drone.saved_cargo",
                        loadout.cargoUsedSlots(), DroneLoadoutData.MAX_CARGO_SLOTS,
                        loadout.cargoTotalItems()).withStyle(ChatFormatting.GREEN));
            }
        }
        tooltip.add(Component.translatable("tooltip.silence_turrets.drone.controls").withStyle(ChatFormatting.DARK_GRAY));
    }
}
