package com.silenceturrets.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/**
 * Clean admin/debug commands replacing raw GameRule integer editing.
 */
public final class TurretCommands {
    private TurretCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("turrets")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    TurretTechSavedData tech = TurretTechSavedData.get(level);
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            "message.silence_turrets.tech_summary",
                            tech.killCount(),
                            100 + tech.damageBonusPercent(),
                            100 + tech.speedBonusPercent(),
                            (int) tech.healthBonus(),
                            String.format("%.2f", tech.healPerSecond()),
                            tech.rangeBonus()
                    ), false);
                    return 1;
                }))
                .then(Commands.literal("addkills")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000))
                                .executes(ctx -> {
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    TurretTechSavedData tech = TurretTechSavedData.get(ctx.getSource().getLevel());
                                    tech.addKills(amount);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Added " + amount + " turret kills. Total: " + tech.killCount()), true);
                                    return 1;
                                })))
        );
    }
}
