package me.sorihiko.dango.neoforge;

import me.sorihiko.dango.party.PartyNet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.UUID;

/**
 * 一起听歌经当前服务器同步的网络包，支持内置服务端和 Dedicated Server。
 * 只负责把一段段文字收发出去，拆包、拼包和房间数据都在 {@link PartyNet}。
 * 通道是可选的：没装这个 mod 的玩家照样能进服务器，只是不会走这条路。
 */
final class PartyNetwork {
    private PartyNetwork() {}

    /** 一个包：一段文字 */
    record Frame(String data) implements CustomPacketPayload {
        static final Type<Frame> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("dangomusic", "party"));
        static final StreamCodec<RegistryFriendlyByteBuf, Frame> CODEC = StreamCodec.of(
            (buf, frame) -> buf.writeUtf(frame.data(), 32767), buf -> new Frame(buf.readUtf(32767)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 分享邀请只从客户端发往服务端；富文本由服务端通过原版系统聊天广播。 */
    record Invite(String roomCode) implements CustomPacketPayload {
        static final Type<Invite> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("dangomusic", "party_invite"));
        static final StreamCodec<RegistryFriendlyByteBuf, Invite> CODEC = StreamCodec.of(
            (buf, invite) -> buf.writeUtf(invite.roomCode(), 8), buf -> new Invite(buf.readUtf(8)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 只注册一次：同一个通道注册两次，新版本的加载器会直接让游戏启动失败 */
    private static boolean registered;

    static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        modBus.addListener(PartyNetwork::onRegister);
        NeoForge.EVENT_BUS.addListener(PartyNetwork::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(PartyNetwork::onServerStopped);
        if (FMLEnvironment.dist == Dist.CLIENT) Client.init();
        PartyNet.INSTANCE.setLink(new PartyNet.Link() {
            @Override
            public boolean toServer(String frame) {
                return FMLEnvironment.dist == Dist.CLIENT && Client.toServer(frame);
            }

            @Override
            public void toPlayer(UUID player, String frame) {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                ServerPlayer p = server == null ? null : server.getPlayerList().getPlayer(player);
                if (p != null && p.connection.hasChannel(Frame.TYPE)) PacketDistributor.sendToPlayer(p, new Frame(frame));
            }
        });
    }

    static boolean share(String roomCode) {
        return FMLEnvironment.dist == Dist.CLIENT && Client.share(roomCode);
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playBidirectional(Frame.TYPE, Frame.CODEC, PartyNetwork::onFrame);
        registrar.playToServer(Invite.TYPE, Invite.CODEC, PartyNetwork::onInvite);
    }

    private static void onInvite(Invite invite, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PartyShare.validRoomCode(invite.roomCode())) return;
        player.getServer().getPlayerList().broadcastSystemMessage(
            PartyShare.message(player.getGameProfile().getName(), invite.roomCode()), false);
    }

    private static void onFrame(Frame frame, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) PartyNet.serverReceived(player.getUUID(), frame.data());
        else PartyNet.clientReceived(frame.data());
    }

    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PartyNet.playerLeft(event.getEntity().getUUID());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        PartyNet.serverStopped();
    }

    /** Dedicated Server 不加载客户端连接和事件类。 */
    private static final class Client {
        static void init() {
            NeoForge.EVENT_BUS.addListener(Client::onClientLoggingOut);
        }

        static boolean toServer(String frame) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection == null || !connection.hasChannel(Frame.TYPE)) return false;
            PacketDistributor.sendToServer(new Frame(frame));
            return true;
        }

        static boolean share(String roomCode) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection == null || !connection.hasChannel(Invite.TYPE)) return false;
            PacketDistributor.sendToServer(new Invite(roomCode));
            return true;
        }

        private static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            PartyNet.clientDisconnected();
        }
    }
}
