package dev.pixy.dualclash.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class DualClashNetworking {
    /** Sent at start and then every second so clients can correct drift. elapsed < 0 means stop. */
    public record State(int attackerId, int defenderId, double x, double y, double z, float yaw,
                        int elapsed, boolean camera, String config) implements CustomPacketPayload {
        public static final Type<State> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("pixydualclash", "state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeInt(p.attackerId); b.writeInt(p.defenderId);
                    b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeFloat(p.yaw);
                    b.writeInt(p.elapsed); b.writeBoolean(p.camera); b.writeUtf(p.config);
                },
                b -> new State(b.readInt(), b.readInt(), b.readDouble(), b.readDouble(), b.readDouble(),
                        b.readFloat(), b.readInt(), b.readBoolean(), b.readUtf()));

        public static State stop() { return new State(-1, -1, 0, 0, 0, 0, -1, false, ""); }

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register() { PayloadTypeRegistry.playS2C().register(State.TYPE, State.CODEC); }
}
