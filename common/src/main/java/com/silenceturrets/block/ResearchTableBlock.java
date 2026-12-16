package com.silenceturrets.block;

import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.util.TacticalNotice;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Research Table workstation:
 * - Salvage spare chips into Precision Components (Small).
 * - Research Tech Shards (Damage / Speed / Heal / Health) by spending materials + turret kills.
 */
public class ResearchTableBlock extends Block {
    public ResearchTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        // Salvage any chip into Precision Components (Small)
        if (stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP
                && ModContent.PRECISION_COMPONENTS_1 != null) {
            if (level instanceof ServerLevel serverLevel) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                ItemStack out = new ItemStack(ModContent.PRECISION_COMPONENTS_1.get());
                if (!player.getInventory().add(out)) player.spawnAtLocation(serverLevel, out);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.salvaged_item", out.getHoverName()));
            }
            return InteractionResult.SUCCESS;
        }

        // Research Tech Shards using materials + 8 turret kills
        Item shard = null;
        int matCost = 4;
        int killCost = 8;
        if (stack.is(Items.FLINT)) {
            shard = ModContent.TECH_DAMAGE_SHARD.get();
        } else if (ModContent.PRECISION_COMPONENTS_2 != null && stack.is(ModContent.PRECISION_COMPONENTS_2.get())) {
            shard = ModContent.TECH_SPEED_SHARD.get();
            matCost = 1;
        } else if (ModContent.SOUL != null && stack.is(ModContent.SOUL.get())) {
            shard = ModContent.TECH_HEAL_SHARD.get();
            matCost = 1;
            killCost = 10;
        } else if (ModContent.PILE_OF_MATERIALS != null && stack.is(ModContent.PILE_OF_MATERIALS.get())) {
            shard = ModContent.TECH_HEALTH_SHARD.get();
            matCost = 3;
        }

        if (shard != null) {
            if (level instanceof ServerLevel serverLevel) {
                TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
                if (!player.getAbilities().instabuild) {
                    if (stack.getCount() < matCost) {
                        TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                                Component.translatable("message.silence_turrets.workstation_missing_item", stack.getHoverName(), matCost));
                        return InteractionResult.FAIL;
                    }
                    if (!tech.consumeKills(killCost)) {
                        TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                                Component.translatable("message.silence_turrets.need_turret_kills", killCost, tech.killCount()));
                        return InteractionResult.FAIL;
                    }
                    stack.shrink(matCost);
                }
                ItemStack out = new ItemStack(shard, 4);
                if (!player.getInventory().add(out)) player.spawnAtLocation(serverLevel, out);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.researched_shards", out.getHoverName()));
            }
            return InteractionResult.SUCCESS;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            OpenTerminalPayload.send(sp, OpenTerminalPayload.TAB_RESEARCH, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
