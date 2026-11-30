"""Source-boundary regression checks; headless startup must also be tested separately."""
from pathlib import Path
import re
import unittest


JAVA = Path(__file__).resolve().parents[2] / "main/java/me/sorihiko/dango/neoforge"
PARTY_PAGE = Path(__file__).resolve().parents[6] / "common/ui/src/main/kotlin/me/sorihiko/dango/musicui/PartyPage.kt"


def outer_body(source):
    # Client-only event signatures must not appear in the outer class: NeoForge
    # reflects over entry/event handler methods even without invoking them.
    body = source.split("public class DangoMusicNeoForge", 1)[-1]
    body = body.split("final class PartyNetwork", 1)[-1]
    return re.split(r"private static final class Client\s*\{", body, maxsplit=1)[0]


class DedicatedServerBoundaries(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.entry = (JAVA / "DangoMusicNeoForge.java").read_text()
        cls.network = (JAVA / "PartyNetwork.java").read_text()

    def test_mod_entry_loads_on_both_sides(self):
        self.assertRegex(self.entry, r'@Mod\("dangomusic"\)')

    def test_network_registered_before_client_only_initialization(self):
        self.assertRegex(self.entry, re.compile(
            r"PartyNetwork\.register\(modBus\);\s*"
            r"if \(FMLEnvironment\.dist == Dist\.CLIENT\)\s*\{\s*Client\.init\(modBus\);"))

    def test_entry_client_event_signatures_are_isolated(self):
        self.assertIn("private static final class Client", self.entry)
        self.assertNotRegex(outer_body(self.entry), r"RenderLivingEvent|ClientTickEvent|ScreenEvent|RegisterKeyMappingsEvent|RegisterClientCommandsEvent")

    def test_network_client_access_is_isolated(self):
        self.assertIn("private static final class Client", self.network)
        self.assertNotRegex(outer_body(self.network), r"Minecraft\.getInstance|ClientPacketListener|ClientPlayerNetworkEvent")
        self.assertIn("FMLEnvironment.dist == Dist.CLIENT && Client.toServer(frame)", self.network)

    def test_replies_use_running_server_not_client_singleplayer_server(self):
        self.assertIn("ServerLifecycleHooks.getCurrentServer()", self.network)
        self.assertNotIn("getSingleplayerServer()", self.network)

    def test_invite_payload_is_optional_client_to_server(self):
        self.assertIn('record Invite(String roomCode)', self.network)
        self.assertIn('"party_invite"', self.network)
        self.assertIn("registrar.playToServer(Invite.TYPE, Invite.CODEC, PartyNetwork::onInvite)", self.network)

    def test_share_requires_server_invite_channel(self):
        self.assertIn("connection.hasChannel(Invite.TYPE)", self.network)
        self.assertIn("PacketDistributor.sendToServer(new Invite(roomCode))", self.network)

    def test_server_broadcasts_native_rich_text_invite(self):
        self.assertIn("PartyShare.validRoomCode(invite.roomCode())", self.network)
        self.assertIn("PartyShare.message(player.getGameProfile().getName(), invite.roomCode())", self.network)
        self.assertIn("broadcastSystemMessage", self.network)

    def test_client_command_and_share_handler_are_registered(self):
        self.assertIn("RegisterClientCommandsEvent", self.entry)
        self.assertIn("PartyShare.registerCommands(event.getDispatcher(), ListenParty.INSTANCE::join)", self.entry)
        self.assertIn("ModernPlatform.INSTANCE.setPartyRoomSharer(PartyNetwork::share)", self.entry)

    def test_party_page_shares_only_with_platform_capability(self):
        page = PARTY_PAGE.read_text()
        self.assertIn("DangoClient.platform.canSharePartyRoom", page)
        self.assertIn("DangoClient.platform.sharePartyRoom(code)", page)
        self.assertIn('I18n.text("Share")', page)
        # Other loaders retain their existing copy button; NeoForge never falls back on a supported client.
        self.assertIn("DangoClient.platform.clipboard = code", page)


if __name__ == "__main__":
    unittest.main()
