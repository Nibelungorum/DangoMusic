package me.sorihiko.dango.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** 一起听邀请使用原版聊天组件，接收端客户端命令负责加入。 */
final class PartyShare {
    private PartyShare() {}

    static Component message(String senderName, String roomCode) {
        MutableComponent link = Component.literal("点击此处加入").withStyle(style -> style
            .withColor(ChatFormatting.AQUA)
            .withUnderlined(true)
            .withClickEvent(new ClickEvent.RunCommand("/dangomusic join " + roomCode)));
        return Component.literal("<" + senderName + ">我的耳机分你一半，快来和我一起听歌吧: ").append(link);
    }

    static boolean validRoomCode(String roomCode) {
        return roomCode != null && roomCode.matches("[A-Z0-9-]{1,8}");
    }
}
