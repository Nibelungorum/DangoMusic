package me.sorihiko.dango.forge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.function.Consumer;

/** 一起听邀请的服务端聊天组件和接收端客户端命令。 */
final class PartyShare {
    private PartyShare() {}

    static Component message(String senderName, String roomCode) {
        MutableComponent link = Component.literal("点击此处加入").withStyle(style -> style
            .withColor(ChatFormatting.AQUA)
            .withUnderlined(true)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/dangomusic join \"" + roomCode + "\"")));
        return Component.literal("<" + senderName + ">我的耳机分你一半，快来和我一起听歌吧: ").append(link);
    }

    static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher, Consumer<String> joiner) {
        dispatcher.register(Commands.literal("dangomusic").then(Commands.literal("join")
            .then(Commands.argument("room", StringArgumentType.string()).executes(context -> {
                joiner.accept(StringArgumentType.getString(context, "room"));
                return 1;
            }))));
    }

    static boolean validRoomCode(String roomCode) {
        return roomCode != null && roomCode.matches("[A-Z0-9-]{1,8}");
    }
}
