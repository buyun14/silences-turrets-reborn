package com.silenceturrets.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/**
 * Clean admin/debug commands replacing raw GameRule integer editing:
 * - /turrets status
 * - /turrets addkills <amount>
 * - /turrets config
 * - /turrets list
 * - /turrets inspect <id>
 */
public final class TurretCommands {
    private TurretCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        com.silenceturrets.drone.station.StationBlock.register(dispatcher);
        com.silenceturrets.drone.DroneFleet.register(dispatcher);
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
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Added " + amount + " turret kills. Total: " + tech.killCount()), true);
                                    return 1;
                                })))
                .then(Commands.literal("config").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                            "[Turret Config rev.%d] DMG:x%.2f | SPD:x%.2f | HP:x%.2f | Caps(DMG:+%d%%, SPD:+%d%%, HP:+%d, Heal:%.2f/s, Rng:+%d) | Mute:%s | FF:%s | Regen:%s | Shards:%.0f%% | Souls:%.0f%%",
                            TurretConfig.revision(),
                            TurretConfig.globalDamageMultiplier(),
                            TurretConfig.globalAttackSpeedMultiplier(),
                            TurretConfig.globalHealthMultiplier(),
                            TurretConfig.maxTechDamageBonusPercent(),
                            TurretConfig.maxTechSpeedBonusPercent(),
                            TurretConfig.maxTechHealthLevels() * 4,
                            TurretConfig.maxTechHealHundredths() / 100.0,
                            TurretConfig.maxTechRangeBonus(),
                            TurretConfig.muteTurretSounds(),
                            TurretConfig.allowFriendlyFire(),
                            TurretConfig.enablePassiveOutOfCombatRegen(),
                            TurretConfig.techShardDropChance() * 100.0,
                            TurretConfig.soulDropChance() * 100.0
                    )), false);
                    return 1;
                }))
                .then(Commands.literal("list").executes(ctx -> {
                    long friendly = TurretDefinitions.all().stream().filter(d -> !d.hostile() && !d.trainingDummy()).count();
                    long hostile = TurretDefinitions.all().stream().filter(TurretDefinition::hostile).count();
                    long dummy = TurretDefinitions.all().stream().filter(TurretDefinition::trainingDummy).count();
                    ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                            "[Turret Registry gen.%d] Total: %d (Friendly: %d, Hostile: %d, Dummy: %d). Use /turrets inspect <id> to inspect stats.",
                            TurretDefinitions.reloadGeneration(),
                            TurretDefinitions.all().size(),
                            friendly, hostile, dummy
                    )), false);
                    return 1;
                }))
                .then(Commands.literal("inspect")
                        .then(Commands.argument("id", StringArgumentType.string())
                                .executes(ctx -> {
                                    String raw = StringArgumentType.getString(ctx, "id");
                                    ResourceLocation id = raw.contains(":") ? ResourceLocation.tryParse(raw) : SilenceTurrets.id(raw);
                                    if (id == null || !TurretDefinitions.contains(id)) {
                                        ctx.getSource().sendFailure(Component.literal("Unknown turret definition: " + raw));
                                        return 0;
                                    }
                                    TurretDefinition d = TurretDefinitions.getOrDefault(id);
                                    ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                                            "[%s] Faction:%s | Tier:%d | HP:%.1f | Armor:%.1f | DMG:%.1f (max %.1f) | CD:%dt | Range:%.1f | Behavior:%s | Hostile:%s",
                                            d.id(), d.faction(), d.tier(), d.baseHealth(), d.baseArmor(),
                                            d.baseDamage(), d.maxDamage(), d.baseCooldownTicks(), d.baseRange(),
                                            d.attackBehaviorId(), d.hostile()
                                    )), false);
                                    return 1;
                                })))
        );
    }
}
