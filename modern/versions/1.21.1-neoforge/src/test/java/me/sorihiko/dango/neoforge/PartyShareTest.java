package me.sorihiko.dango.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartyShareTest {
    @Test
    void messageHasExactTextAndRunCommandOnJoinLink() {
        Component message = PartyShare.message("晚安因人而异", "D-ABCDE");

        assertEquals("<晚安因人而异>我的耳机分你一半，快来和我一起听歌吧: 点击此处加入", message.getString());
        assertNull(message.getStyle().getClickEvent());
        assertEquals(1, message.getSiblings().size());
        Component link = message.getSiblings().get(0);
        assertEquals("点击此处加入", link.getString());
        ClickEvent click = link.getStyle().getClickEvent();
        assertNotNull(click);
        assertEquals(ClickEvent.Action.RUN_COMMAND, click.getAction());
        assertEquals("/dangomusic join D-ABCDE", click.getValue());
    }

    @Test
    void commandPassesOneStringArgumentToJoin() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        List<String> joined = new ArrayList<>();
        PartyShare.registerCommands(dispatcher, joined::add);

        assertEquals(1, dispatcher.execute("dangomusic join \"D-ABCDE\"", null));
        assertEquals(List.of("D-ABCDE"), joined);
    }

    @Test
    void commandUsesQuotableStringArgument() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        PartyShare.registerCommands(dispatcher, code -> { });

        CommandNode<CommandSourceStack> room = dispatcher.getRoot().getChild("dangomusic").getChild("join").getChild("room");
        StringArgumentType argument = (StringArgumentType) ((ArgumentCommandNode<?, ?>) room).getType();
        assertEquals(StringArgumentType.StringType.QUOTABLE_PHRASE, argument.getType());
    }

    @Test
    void roomCodeValidationRejectsEmptyLongAndNonAsciiValues() {
        assertTrue(PartyShare.validRoomCode("D-ABCDE"));
        assertFalse(PartyShare.validRoomCode(null));
        assertFalse(PartyShare.validRoomCode(""));
        assertFalse(PartyShare.validRoomCode("D-ABCDEFGH"));
        assertFalse(PartyShare.validRoomCode("D-房间"));
    }
}
