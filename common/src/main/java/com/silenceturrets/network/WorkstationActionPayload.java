package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TurretFaction;
import com.silenceturrets.block.entity.ArmoryLogisticsBlockEntity;
import com.silenceturrets.drone.item.CompanionDroneItem;
import com.silenceturrets.item.TurretPlacerItem;
import com.silenceturrets.item.TurretSubmarinePlacerItem;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.util.TacticalNotice;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * C2S payload executing declarative workstation actions from WorkstationTerminalScreen
 * with strict server-side distance, inventory, and kill-count validation.
 */
public record WorkstationActionPayload(BlockPos blockPos, int category, int actionIndex) implements CustomPacketPayload {
    public static final int CAT_CORE_UPGRADE = 1;
    public static final int CAT_RESEARCH = 2;
    public static final int CAT_LABORATORY = 3;
    public static final int CAT_SHOP = 4;
    public static final int CAT_MAINTENANCE = 5;
    public static final int CAT_LOGISTICS = 6;

    public static final Type<WorkstationActionPayload> TYPE = new Type<>(SilenceTurrets.id("workstation_action"));

    public static final StreamCodec<ByteBuf, WorkstationActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WorkstationActionPayload::blockPos,
            ByteBufCodecs.VAR_INT, WorkstationActionPayload::category,
            ByteBufCodecs.VAR_INT, WorkstationActionPayload::actionIndex,
            WorkstationActionPayload::new
    );

    public record CoreRule(Supplier<Item> input, Supplier<Item> output, Item material, int materialCount, int killsRequired) {
    }

    public static List<CoreRule> coreRules() {
        return List.of(
                new CoreRule(ModContent.DRIVING_CORE_1, ModContent.DRIVING_CORE_2, Items.IRON_INGOT, 4, 0),
                new CoreRule(ModContent.DRIVING_CORE_2, ModContent.DRIVING_CORE_3, Items.IRON_INGOT, 8, 10),
                new CoreRule(ModContent.DRIVING_CORE_3, ModContent.DRIVING_CORE_4, Items.IRON_INGOT, 12, 8),
                new CoreRule(ModContent.ACID_CORE_1, ModContent.ACID_CORE_2, Items.COPPER_INGOT, 16, 8),
                new CoreRule(ModContent.ACID_CORE_2, ModContent.ACID_CORE_3, Items.COPPER_INGOT, 32, 10),
                new CoreRule(ModContent.NETHER_CORE_1, ModContent.NETHER_CORE_2, Items.GOLD_INGOT, 8, 4),
                new CoreRule(ModContent.NETHER_CORE_2, ModContent.NETHER_CORE_3, Items.GOLD_INGOT, 12, 6),
                new CoreRule(ModContent.NETHER_CORE_3, ModContent.NETHER_CORE_4, Items.GOLD_INGOT, 16, 10)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(WorkstationActionPayload payload, ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (player.distanceToSqr(payload.blockPos().getX() + 0.5, payload.blockPos().getY() + 0.5, payload.blockPos().getZ() + 0.5) > 81.0) {
            return;
        }
        switch (payload.category()) {
            case CAT_CORE_UPGRADE -> handleCoreUpgrade(level, player, payload.actionIndex());
            case CAT_RESEARCH -> handleResearch(level, player, payload.actionIndex());
            case CAT_LABORATORY -> handleLaboratory(level, player, payload.actionIndex());
            case CAT_SHOP -> handleShop(level, player, payload.actionIndex());
            case CAT_MAINTENANCE -> handleMaintenance(level, player, payload.actionIndex());
            case CAT_LOGISTICS -> handleLogistics(level, player, payload.blockPos(), payload.actionIndex());
            default -> {
            }
        }
        TurretTechSavedData.syncToPlayer(player);
    }

    private static void handleCoreUpgrade(ServerLevel level, ServerPlayer player, int index) {
        List<CoreRule> rules = coreRules();
        if (index < 0 || index >= rules.size()) {
            return;
        }
        CoreRule rule = rules.get(index);
        if (rule.input() == null || rule.output() == null) {
            return;
        }
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        if (!player.getAbilities().instabuild) {
            if (countItem(player, rule.input().get()) < 1) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.workstation_missing_item",
                                new ItemStack(rule.input().get()).getHoverName(), 1));
                return;
            }
            if (countItem(player, rule.material()) < rule.materialCount()) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.workstation_missing_item",
                                new ItemStack(rule.material()).getHoverName(), rule.materialCount()));
                return;
            }
            if (tech.killCount() < rule.killsRequired()) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.need_turret_kills", rule.killsRequired(), tech.killCount()));
                return;
            }
            consumeItem(player, rule.input().get(), 1);
            consumeItem(player, rule.material(), rule.materialCount());
            tech.consumeKills(rule.killsRequired());
        }
        ItemStack upgraded = new ItemStack(rule.output().get());
        giveOrDrop(level, player, upgraded);
        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.core_upgraded", upgraded.getHoverName()));
        playOkSound(level, player);
    }

    private static void handleResearch(ServerLevel level, ServerPlayer player, int index) {
        // 0=Damage, 1=Speed, 2=Heal, 3=Health, 4=Salvage first chip in inventory, 5=Unlock Global Loot Siphon Network
        if (index == 5) {
            TurretTechSavedData tech = TurretTechSavedData.get(level);
            if (tech.lootSiphonUnlocked()) {
                TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.siphon_already_unlocked"));
                return;
            }
            if (!player.getAbilities().instabuild) {
                if (countItem(player, Items.ENDER_PEARL) < 1) {
                    TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                            Component.translatable("message.silence_turrets.workstation_missing_item",
                                    new ItemStack(Items.ENDER_PEARL).getHoverName(), 1));
                    return;
                }
                if (countItem(player, Items.HOPPER) < 1) {
                    TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                            Component.translatable("message.silence_turrets.workstation_missing_item",
                                    new ItemStack(Items.HOPPER).getHoverName(), 1));
                    return;
                }
                if (!tech.consumeKills(40)) {
                    TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                            Component.translatable("message.silence_turrets.need_turret_kills", 40, tech.killCount()));
                    return;
                }
                consumeItem(player, Items.ENDER_PEARL, 1);
                consumeItem(player, Items.HOPPER, 1);
            }
            tech.unlockLootSiphon();
            TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.siphon_unlocked"));
            playOkSound(level, player);
            return;
        }
        if (index == 4) {
            if (ModContent.PRECISION_COMPONENTS_1 == null) {
                return;
            }
            int slot = findFirstChipSlot(player);
            if (!player.getAbilities().instabuild && slot < 0) {
                TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                        Component.translatable("message.silence_turrets.no_chip_to_salvage"));
                return;
            }
            if (!player.getAbilities().instabuild) {
                player.getInventory().getItem(slot).shrink(1);
            }
            ItemStack out = new ItemStack(ModContent.PRECISION_COMPONENTS_1.get());
            giveOrDrop(level, player, out);
            TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.salvaged_item", out.getHoverName()));
            playOkSound(level, player);
            return;
        }
        Item mat;
        int matCost;
        int killCost;
        Supplier<Item> shardSup;
        switch (index) {
            case 0 -> { mat = Items.FLINT; matCost = 4; killCost = 8; shardSup = ModContent.TECH_DAMAGE_SHARD; }
            case 1 -> { mat = ModContent.PRECISION_COMPONENTS_2.get(); matCost = 1; killCost = 8; shardSup = ModContent.TECH_SPEED_SHARD; }
            case 2 -> { mat = ModContent.SOUL.get(); matCost = 1; killCost = 10; shardSup = ModContent.TECH_HEAL_SHARD; }
            case 3 -> { mat = ModContent.PILE_OF_MATERIALS.get(); matCost = 3; killCost = 8; shardSup = ModContent.TECH_HEALTH_SHARD; }
            default -> { return; }
        }
        if (shardSup == null) {
            return;
        }
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        if (!player.getAbilities().instabuild) {
            if (countItem(player, mat) < matCost) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.workstation_missing_item",
                                new ItemStack(mat).getHoverName(), matCost));
                return;
            }
            if (!tech.consumeKills(killCost)) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.need_turret_kills", killCost, tech.killCount()));
                return;
            }
            consumeItem(player, mat, matCost);
        }
        ItemStack out = new ItemStack(shardSup.get(), 4);
        giveOrDrop(level, player, out);
        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.researched_shards", out.getHoverName()));
        playOkSound(level, player);
    }

    private static void handleLaboratory(ServerLevel level, ServerPlayer player, int index) {
        Item baseArmor;
        Item catalyst;
        int catCount;
        Item result;
        switch (index) {
            case 0 -> { baseArmor = ModContent.IRON_ARMOR_1.get(); catalyst = Items.DIAMOND; catCount = 2; result = ModContent.THORN_ARMOR_1.get(); }
            case 1 -> { baseArmor = ModContent.IRON_ARMOR_1.get(); catalyst = Items.SLIME_BALL; catCount = 8; result = ModContent.SLIME_ARMOR_1.get(); }
            case 2 -> { baseArmor = ModContent.DIAMOND_ARMOR_1.get(); catalyst = Items.NETHERITE_INGOT; catCount = 1; result = ModContent.NETHERITE_ARMOR_1.get(); }
            case 3 -> {
                if (ModContent.SCAVENGER_CHIP == null || ModContent.PRECISION_COMPONENTS_1 == null) return;
                baseArmor = ModContent.PRECISION_COMPONENTS_1.get();
                catalyst = Items.HOPPER;
                catCount = 1;
                result = ModContent.SCAVENGER_CHIP.get();
            }
            default -> { return; }
        }
        if (!player.getAbilities().instabuild) {
            if (countItem(player, baseArmor) < 1) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.workstation_missing_item",
                                new ItemStack(baseArmor).getHoverName(), 1));
                return;
            }
            if (countItem(player, catalyst) < catCount) {
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.workstation_missing_item",
                                new ItemStack(catalyst).getHoverName(), catCount));
                return;
            }
            consumeItem(player, baseArmor, 1);
            consumeItem(player, catalyst, catCount);
        }
        ItemStack out = new ItemStack(result);
        giveOrDrop(level, player, out);
        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.synthesized_item", out.getHoverName()));
        playOkSound(level, player);
    }

    private static void handleShop(ServerLevel level, ServerPlayer player, int index) {
        if (ModContent.COIN == null) {
            return;
        }
        switch (index) {
            case 0 -> exchangeForCoins(level, player, Items.DIAMOND, 6);
            case 1 -> exchangeForCoins(level, player, Items.GOLD_INGOT, 2);
            case 2 -> {
                int slot = findFirstChipSlot(player);
                if (!player.getAbilities().instabuild && slot < 0) {
                    TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                            Component.translatable("message.silence_turrets.no_chip_to_salvage"));
                    return;
                }
                if (!player.getAbilities().instabuild) {
                    player.getInventory().getItem(slot).shrink(1);
                }
                ItemStack coins = new ItemStack(ModContent.COIN.get(), 1);
                giveOrDrop(level, player, coins);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.coins_gained", 1, coins.getHoverName()));
                playOkSound(level, player);
            }
            case 3 -> {
                if (!player.getAbilities().instabuild && countItem(player, ModContent.COIN.get()) < 4) {
                    TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                            Component.translatable("message.silence_turrets.workstation_missing_item",
                                    new ItemStack(ModContent.COIN.get()).getHoverName(), 4));
                    return;
                }
                if (!player.getAbilities().instabuild) {
                    consumeItem(player, ModContent.COIN.get(), 4);
                }
                List<Supplier<Item>> pool = List.of(
                        ModContent.POWER_CHIP_1, ModContent.POWER_CHIP_2, ModContent.QUICK_LOADING_1,
                        ModContent.SPEED_FORCE_1, ModContent.FURY_CHIP_1, ModContent.TACTICAL_CHIP_1,
                        ModContent.MULTISHOT_1, ModContent.BURSTS_1, ModContent.STRAFING_1,
                        ModContent.RUBBER_BAND_1, ModContent.DRY_ICE_1, ModContent.EXPLOSIVES_1,
                        ModContent.ENERGY_SHIELD, ModContent.PIERCING_1, ModContent.LIGHTNING_CHAIN_1,
                        ModContent.OVERLOAD_1, ModContent.STRONG_ACIDITY_1,
                        ModContent.LARGE_FIREWORKS_1, ModContent.LARGE_FIREWORKS_2
                );
                ItemStack reward = new ItemStack(pool.get(level.getRandom().nextInt(pool.size())).get());
                giveOrDrop(level, player, reward);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.dispensed_item", reward.getHoverName()));
                playOkSound(level, player);
            }
            case 4 -> {
                if (ModContent.NETHER_WART_SAUCE == null) {
                    return;
                }
                if (!player.getAbilities().instabuild && countItem(player, ModContent.NETHER_WART_SAUCE.get()) < 4) {
                    TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                            Component.translatable("message.silence_turrets.workstation_missing_item",
                                    new ItemStack(ModContent.NETHER_WART_SAUCE.get()).getHoverName(), 4));
                    return;
                }
                if (!player.getAbilities().instabuild) {
                    consumeItem(player, ModContent.NETHER_WART_SAUCE.get(), 4);
                }
                List<Supplier<Item>> pool = List.of(
                        ModContent.SOUL_CONTAINER_1, ModContent.BLOOD_MAGIC_1,
                        ModContent.PLAGUE_CHIP_1, ModContent.FURY_CHIP_1, ModContent.CRYO_PRISM
                );
                ItemStack reward = new ItemStack(pool.get(level.getRandom().nextInt(pool.size())).get());
                giveOrDrop(level, player, reward);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.purchased_item", reward.getHoverName()));
                playOkSound(level, player);
            }
            default -> {
            }
        }
    }

    private static void exchangeForCoins(ServerLevel level, ServerPlayer player, Item input, int yield) {
        if (!player.getAbilities().instabuild && countItem(player, input) < 1) {
            TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                    Component.translatable("message.silence_turrets.workstation_missing_item",
                            new ItemStack(input).getHoverName(), 1));
            return;
        }
        if (!player.getAbilities().instabuild) {
            consumeItem(player, input, 1);
        }
        ItemStack coins = new ItemStack(ModContent.COIN.get(), yield);
        giveOrDrop(level, player, coins);
        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.coins_gained", yield, coins.getHoverName()));
        playOkSound(level, player);
    }

    private static void handleMaintenance(ServerLevel level, ServerPlayer player, int slotIndex) {
        // slotIndex == -1 => repair ALL damaged placers in inventory; otherwise repair specific inventory slot
        int repairedCount = 0;
        int start = slotIndex < 0 ? 0 : slotIndex;
        int end = slotIndex < 0 ? player.getInventory().getContainerSize() : Math.min(slotIndex + 1, player.getInventory().getContainerSize());

        for (int i = start; i < end; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isDamaged()) {
                continue;
            }
            TurretFaction faction;
            if (s.getItem() instanceof TurretPlacerItem placer) {
                faction = placer.getDefinition().faction();
            } else if (s.getItem() instanceof TurretSubmarinePlacerItem || s.getItem() instanceof CompanionDroneItem) {
                faction = TurretFaction.DRIVING;
            } else {
                continue;
            }
            while (s.isDamaged()) {
                if (!player.getAbilities().instabuild) {
                    Item material = s.getItem() instanceof CompanionDroneItem && countItem(player, ModContent.REPAIR_SUPPLIES.get()) > 0
                            ? ModContent.REPAIR_SUPPLIES.get() : faction.repairIngot();
                    if (countItem(player, material) < 1) {
                        if (slotIndex >= 0 && repairedCount == 0) {
                            TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                                    Component.translatable("message.silence_turrets.need_repair_ingot",
                                            new ItemStack(faction.repairIngot()).getHoverName()));
                        }
                        break;
                    }
                    consumeItem(player, material, 1);
                }
                s.setDamageValue(Math.max(0, s.getDamageValue() - faction.repairValue()));
                repairedCount++;
                if (slotIndex >= 0) {
                    break; // Single step or full? Full repair feels super crisp, loop finishes unless out of ingots!
                }
            }
        }
        if (repairedCount > 0) {
            TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.repaired_turret"));
            playOkSound(level, player);
        } else if (slotIndex < 0) {
            TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.maintenance_none"));
        }
    }

    private static void handleLogistics(ServerLevel level, ServerPlayer player, BlockPos pos, int index) {
        ArmoryLogisticsBlockEntity bench = level.getBlockEntity(pos) instanceof ArmoryLogisticsBlockEntity be ? be : null;
        if (index == 0) {
            // Harvest all friendly turrets within 32 blocks (into bench if opened from bench, else straight to player)
            int count = ArmoryLogisticsBlockEntity.harvestNearbyTurrets(level, pos, bench, bench == null ? player : null);
            if (count > 0) {
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.logistics_harvested", count));
            } else {
                TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.logistics_empty"));
            }
        } else if (index == 1) {
            // Drain bench vault into player inventory (first pulling any buffered turret drops if bench exists)
            int harvested = ArmoryLogisticsBlockEntity.harvestNearbyTurrets(level, pos, bench, bench == null ? player : null);
            int drained = bench != null ? bench.drainAllToPlayer(level, player) : 0;
            int total = bench != null ? drained : harvested;
            if (total > 0) {
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.logistics_collected", total));
            } else {
                TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.logistics_empty"));
            }
        }
    }

    private static int countItem(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    private static void consumeItem(ServerPlayer player, Item item, int count) {
        int rem = count;
        for (int i = 0; i < player.getInventory().getContainerSize() && rem > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(rem, s.getCount());
                s.shrink(take);
                rem -= take;
            }
        }
    }

    private static int findFirstChipSlot(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP) {
                return i;
            }
        }
        return -1;
    }

    private static void giveOrDrop(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation(level, stack);
        }
    }

    private static void playOkSound(ServerLevel level, ServerPlayer player) {
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.65F, 1.35F);
    }
}
