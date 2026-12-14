package com.silenceturrets.fabric;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.command.TurretCommands;
import com.silenceturrets.network.TurretActionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Fabric entrypoint wiring :common gameplay into Fabric API registries, networking, and commands.
 */
public final class SilenceTurretsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SilenceTurrets.init();
        PayloadTypeRegistry.playC2S().register(TurretActionPayload.TYPE, TurretActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TurretActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> TurretActionPayload.handleServer(payload, context.player())));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                TurretCommands.register(dispatcher));
    }
}
