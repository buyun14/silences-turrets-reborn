package com.silenceturrets.drone.item;

import com.silenceturrets.drone.DronePilotManager;
import com.silenceturrets.registry.ModContent;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;

/**
 * Tactical Drone FPV Controller item:
 * - Right-Click: links to your last piloted or first deployed Companion Drone.
 * - Shift + Right-Click: cycles to the next deployed drone pod and links.
 * - Keeping it anywhere in your inventory also unlocks the quick-link hotkey (V).
 */
public class DroneControllerItem extends Item {
    public DroneControllerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            if (DronePilotManager.connectOrCycle(sp, player.isShiftKeyDown())) {
                sp.getCooldowns().addCooldown(this, 8);
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    public static boolean hasControllerInInventory(Player player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        if (ModContent.DRONE_CONTROLLER == null) {
            return false;
        }
        Item controller = ModContent.DRONE_CONTROLLER.get();
        if (player.getMainHandItem().is(controller) || player.getOffhandItem().is(controller)) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(controller)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                java.util.List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.silence_turrets.drone_controller.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.silence_turrets.drone_controller.2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.silence_turrets.drone_controller.3").withStyle(ChatFormatting.DARK_GRAY));
    }
}
