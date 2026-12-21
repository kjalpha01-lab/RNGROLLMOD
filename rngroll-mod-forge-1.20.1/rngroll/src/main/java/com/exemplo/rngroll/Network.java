package com.exemplo.rngroll;

import com.exemplo.rngroll.client.ClientHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Network {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RngRoll.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Sync(int objective, int progress, int rolls) {}
    public record Spin(int reward) {}
    public record Request() {}

    public static void register() {
        CHANNEL.registerMessage(0, Sync.class,
                (m, buf) -> { buf.writeInt(m.objective()); buf.writeInt(m.progress()); buf.writeInt(m.rolls()); },
                buf -> new Sync(buf.readInt(), buf.readInt(), buf.readInt()),
                Network::handleSync);
        CHANNEL.registerMessage(1, Spin.class,
                (m, buf) -> buf.writeInt(m.reward()),
                buf -> new Spin(buf.readInt()),
                Network::handleSpin);
        CHANNEL.registerMessage(2, Request.class,
                (Request m, FriendlyByteBuf buf) -> {},
                buf -> new Request(),
                Network::handleRequest);
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    private static void handleSync(Sync m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.sync(m)));
        ctx.get().setPacketHandled(true);
    }

    private static void handleSpin(Spin m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.spin(m)));
        ctx.get().setPacketHandled(true);
    }

    private static void handleRequest(Request m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) ServerEvents.startRoll(player);
        });
        ctx.get().setPacketHandled(true);
    }
}
