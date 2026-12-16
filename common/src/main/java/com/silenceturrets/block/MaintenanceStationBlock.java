package com.silenceturrets.block;

import com.silenceturrets.network.OpenTerminalPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import com.silenceturrets.api.TurretFaction;
import com.silenceturrets.item.TurretPlacerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Maintenance Station MVP workstation:
 * Right-click while holding a damaged TurretPlacerItem to consume the faction's repair ingot
 * (Iron for Driving/Electric/Support, Copper for Acid, Gold for Nether) and restore durability.
 */
public class MaintenanceStationBlock extends Block {
    public MaintenanceStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof TurretPlacerItem placer && stack.isDamaged()) {
            if (!level.isClientSide()) {
                TurretFaction faction = placer.getDefinition().faction();
                int slot = findIngot(player, faction.repairIngot());
                if (!player.getAbilities().instabuild && slot < 0) {
                    player.displayClientMessage(Component.translatable(
                            "message.silence_turrets.need_repair_ingot",
                            faction.repairIngot().getName(new ItemStack(faction.repairIngot()))
                    ), true);
                    return ItemInteractionResult.FAIL;
                }
                if (!player.getAbilities().instabuild) {
                    player.getInventory().getItem(slot).shrink(1);
                }
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - faction.repairValue()));
                player.displayClientMessage(Component.translatable("message.silence_turrets.repaired_turret"), true);
            }
            return ItemInteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    private static int findIngot(Player player, net.minecraft.world.item.Item ingot) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ingot)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            OpenTerminalPayload.send(sp, OpenTerminalPayload.TAB_MAINTENANCE, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
