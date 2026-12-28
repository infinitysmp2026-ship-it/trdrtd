package dev.pixy.dualclash.client;

import dev.pixy.dualclash.network.DualClashNetworking.State;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class PixyDualClashClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(State.TYPE, (state, context) -> ClientFight.receive(state));
        ClientTickEvents.END_CLIENT_TICK.register(ClientFight::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientFight.clear());
    }
}
