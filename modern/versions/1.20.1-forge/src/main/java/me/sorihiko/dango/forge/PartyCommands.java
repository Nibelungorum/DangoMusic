package me.sorihiko.dango.forge;

import me.sorihiko.dango.party.ListenParty;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** 只在客户端处理命令提示；等待异步加入完成后才报成功。 */
final class PartyCommands {
    private static String pendingRoom;
    private static ClientPacketListener pendingConnection;

    private PartyCommands() {}

    static void join(String roomCode) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        ListenParty party = ListenParty.INSTANCE;
        if (party.getRole() != ListenParty.Role.NONE) {
            minecraft.player.sendSystemMessage(Component.literal("你已经在一起听歌了: " + party.getCode())
                .withStyle(ChatFormatting.YELLOW));
            return;
        }
        if (party.getBusy()) return;
        pendingRoom = roomCode.trim().toUpperCase(Locale.ROOT);
        pendingConnection = minecraft.getConnection();
        party.join(roomCode);
    }

    static void tick() {
        if (pendingRoom == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() != pendingConnection) {
            pendingRoom = null;
            pendingConnection = null;
            return;
        }
        ListenParty party = ListenParty.INSTANCE;
        if (party.getBusy()) return;
        boolean joined = party.getRole() == ListenParty.Role.MEMBER
            && pendingRoom.equals(party.getCode()) && party.getStatus().isEmpty();
        pendingRoom = null;
        pendingConnection = null;
        if (joined) {
            minecraft.player.sendSystemMessage(Component.literal("你已加入一起听歌")
                .withStyle(ChatFormatting.GREEN));
        }
    }
}
