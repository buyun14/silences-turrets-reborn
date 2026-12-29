package com.silenceturrets.drone.station;

import net.minecraft.world.ItemInteractionResult;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.registry.ModContent;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class StationBlock extends Block {
    private static final TagKey<Item> REDSTONE = tag("redstone");
    private static final TagKey<Item> COAL = tag("coal");
    private static final TagKey<Item> SHARD = tag("shard");
    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, SilenceTurrets.id("station_fuels/" + id));
    }

    public StationBlock(Properties properties) { super(properties); }

    public static boolean canBreak(Level level, BlockPos pos, BlockState state, Player player) {
        if (!(state.getBlock() instanceof StationBlock) || !(level instanceof ServerLevel world)) return true;
        var node = StationNetwork.get(world.getServer()).at(world, pos);
        return node == null || node.allows(world.getServer(), player.getUUID(), StationAccess.Right.MANAGE)
                || player instanceof ServerPlayer sp && sp.hasPermissions(2);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        if (level instanceof ServerLevel world && by instanceof ServerPlayer player)
            StationNetwork.get(world.getServer()).place(world, pos, player.getUUID());
    }

    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, world, pos, next, moved);
        if (state.is(next.getBlock()) || !(world instanceof ServerLevel level)) return;
        SignalStation old = StationNetwork.get(level.getServer()).remove(level, pos);
        if (old != null) popResource(level, pos, old.stock.removeItemNoUpdate(0));
        if (old != null && old.module) popResource(level, pos, new ItemStack(ModContent.DIMENSION_RELAY.get()));
    }

    private static Component message(String key, Object... args) {
        return Component.translatable("station.silence_turrets." + key, args);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel world) {
            var net = StationNetwork.get(world.getServer());
            var node = net.at(world, pos);
            if (node == null || !(node.allows(world.getServer(), player.getUUID(), StationAccess.Right.SIGNAL)
                    || node.allows(world.getServer(), player.getUUID(), StationAccess.Right.MANAGE))) {
                player.sendSystemMessage(message("denied"));
            } else {
                String status = node.limited ? "limited" : !node.running ? "sleep" : node.linked ? "linked"
                        : node.peer != null ? "waiting" : node.module ? "module" : "local";
                player.sendSystemMessage(message("status", message(status), node.energy, net.rules().capacity(),
                        node.cost, node.drones, node.chunks, net.rules().range()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level instanceof ServerLevel world)) return ItemInteractionResult.SUCCESS;
        var net = StationNetwork.get(world.getServer());
        var node = net.at(world, pos);
        if (node == null || !node.allows(world.getServer(), player.getUUID(), StationAccess.Right.MANAGE)) {
            player.sendSystemMessage(message("denied"));
            return ItemInteractionResult.FAIL;
        }
        var r = net.rules();
        int value = stack.is(SHARD) ? r.shard() : stack.is(COAL) ? r.coal() : stack.is(REDSTONE) ? r.redstone() : 0;
        if (stack.is(ModContent.DIMENSION_RELAY.get()) && !node.module) {
            node.module = true;
            net.setDirty();
        } else if (value > 0 && r.capacity() - node.energy >= value) {
            node.energy(node.energy + value);
        } else {
            player.sendSystemMessage(message("fuel"));
            return ItemInteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        useWithoutItem(state, level, pos, player, hit);
        return ItemInteractionResult.SUCCESS;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("dronebase");
        root.then(Commands.literal("scan").executes(ctx -> {
            var p = ctx.getSource().getPlayerOrException();
            if (StationNetwork.get(ctx.getSource().getServer()).readReport(p)) return 1;
            p.sendSystemMessage(message("no_scan"));
            return 0;
        }));
        root.then(Commands.literal("focus").executes(ctx -> {
            var p = ctx.getSource().getPlayerOrException();
            var net = StationNetwork.get(ctx.getSource().getServer());
            boolean ok = net.guard().focus(p, net.rules());
            p.sendSystemMessage(message(ok ? "focus" : "no_focus"));
            return ok ? 1 : 0;
        }));
        root.then(Commands.literal("scout").executes(ctx -> scout(ctx.getSource(), null))
                .then(Commands.argument("x", IntegerArgumentType.integer(-30000000, 30000000))
                    .then(Commands.argument("z", IntegerArgumentType.integer(-30000000, 30000000))
                        .executes(ctx -> scout(ctx.getSource(), new BlockPos(IntegerArgumentType.getInteger(ctx, "x"),
                                0, IntegerArgumentType.getInteger(ctx, "z")))))));
        for (String name : new String[]{"backpack", "convert", "rescue", "field"}) {
            root.then(Commands.literal(name).then(Commands.argument("enabled", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                    .executes(ctx -> {
                        var p = ctx.getSource().getPlayerOrException();
                        boolean on = com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "enabled");
                        int flag = switch (name) {
                            case "backpack" -> StationNetwork.BACKPACK;
                            case "convert" -> StationNetwork.CONVERT;
                            case "field" -> StationNetwork.FIELD;
                            default -> StationNetwork.DISABLE_RESCUE;
                        };
                        StationNetwork.get(ctx.getSource().getServer()).option(p.getUUID(), flag, name.equals("rescue") != on);
                        p.sendSystemMessage(message("updated"));
                        return 1;
                    })));
        }
        for (String action : new String[]{"stock", "deposit", "withdraw", "pair", "unlink", "remove_module"}) {
            root.then(Commands.literal(action).executes(ctx -> run(ctx.getSource(), action, "", null)));
        }
        for (String action : new String[]{"allow", "deny", "clear"}) {
            var who = Commands.argument("source", StringArgumentType.word());
            for (var right : StationAccess.Right.values()) {
                who.then(Commands.literal(right.name().toLowerCase(Locale.ROOT))
                        .executes(ctx -> run(ctx.getSource(), action, StringArgumentType.getString(ctx, "source"), right)));
            }
            root.then(Commands.literal(action).then(who));
        }
        dispatcher.register(root);
    }

    private static int scout(CommandSourceStack source, BlockPos waypoint)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = source.getPlayerOrException();
        boolean queued = StationNetwork.get(source.getServer()).dispatch(p, waypoint);
        p.sendSystemMessage(message(queued ? "scout_queue" : "scout_denied"));
        return queued ? 1 : 0;
    }

    private static int run(CommandSourceStack source, String action, String who, StationAccess.Right right)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        var level = source.getLevel();
        var server = level.getServer();
        var net = StationNetwork.get(server);
        if (!(player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK || player.level() != level) return fail(player);
        var n = net.at(level, hit.getBlockPos());
        UUID user = player.getUUID();
        if (n == null || !n.allows(server, user, StationAccess.Right.MANAGE)) return fail(player);
        if (right == null) {
            if (action.equals("stock") || action.equals("deposit") || action.equals("withdraw")) {
                if (!n.owner.equals(user)) return fail(player);
                var held = player.getMainHandItem();
                if (action.equals("deposit")) {
                    if (!FieldRepair.accepts(held) || !n.stock.canAddItem(held)) return fail(player);
                    player.setItemInHand(InteractionHand.MAIN_HAND, n.stock.addItem(held.copy()));
                } else if (action.equals("withdraw")) {
                    var stored = n.stock.removeItem(0, n.stock.getMaxStackSize());
                    if (!stored.isEmpty() && !player.getInventory().add(stored)) player.spawnAtLocation(stored, .3F);
                }
                var stack = n.stock.getItem(0);
                player.sendSystemMessage(message("stock", stack.getHoverName(), stack.getCount()));
                return 1;
            }
            if (action.equals("pair")) {
                String result = net.pair(server, user, n);
                player.sendSystemMessage(message(result));
                return result.equals("denied") ? 0 : 1;
            }
            net.unlink(n);
            if (action.equals("remove_module") && n.module) {
                n.module = false;
                var module = new ItemStack(ModContent.DIMENSION_RELAY.get());
                if (!player.getInventory().add(module)) player.spawnAtLocation(module, .3F);
            }
        } else {
            if (!n.owner.equals(user)) return fail(player);
            if (Arrays.asList(StationAccess.GROUPS).contains(who)) {
                if (action.equals("deny")) return fail(player);
            } else {
                var target = server.getPlayerList().getPlayerByName(who);
                if (target != null) who = target.getUUID().toString();
                else try { who = UUID.fromString(who).toString(); }
                catch (IllegalArgumentException badName) { return fail(player); }
            }
            n.grant(who, right, action);
        }
        player.sendSystemMessage(message("updated"));
        return 1;
    }

    private static int fail(ServerPlayer player) {
        player.sendSystemMessage(message("denied"));
        return 0;
    }
}
