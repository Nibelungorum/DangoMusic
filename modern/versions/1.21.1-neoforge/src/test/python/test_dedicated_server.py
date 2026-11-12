"""Source-boundary regression checks; headless startup must also be tested separately."""
from pathlib import Path
import re
import unittest


JAVA = Path(__file__).resolve().parents[2] / "main/java/me/sorihiko/dango/neoforge"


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
        self.assertNotRegex(outer_body(self.entry), r"RenderLivingEvent|ClientTickEvent|ScreenEvent|RegisterKeyMappingsEvent")

    def test_network_client_access_is_isolated(self):
        self.assertIn("private static final class Client", self.network)
        self.assertNotRegex(outer_body(self.network), r"Minecraft\.getInstance|ClientPacketListener|ClientPlayerNetworkEvent")
        self.assertIn("FMLEnvironment.dist == Dist.CLIENT && Client.toServer(frame)", self.network)

    def test_replies_use_running_server_not_client_singleplayer_server(self):
        self.assertIn("ServerLifecycleHooks.getCurrentServer()", self.network)
        self.assertNotIn("getSingleplayerServer()", self.network)


if __name__ == "__main__":
    unittest.main()
