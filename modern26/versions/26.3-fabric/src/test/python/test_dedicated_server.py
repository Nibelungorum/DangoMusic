"""Source-boundary checks, not a substitute for a headless runtime test."""
import json
from pathlib import Path
import re
import unittest


MAIN = Path(__file__).resolve().parents[2] / "main"
JAVA = MAIN / "java/me/sorihiko/dango/fabric"


class DedicatedServerBoundaries(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.metadata = json.loads((MAIN / "resources/fabric.mod.json").read_text())
        cls.client = (JAVA / "DangoMusicFabric.java").read_text()
        common = JAVA / "DangoMusicFabricCommon.java"
        cls.common = common.read_text() if common.exists() else ""
        cls.network = (JAVA / "PartyNetwork.java").read_text()

    def test_metadata_loads_on_both_sides(self):
        self.assertEqual("*", self.metadata["environment"])
        self.assertEqual(["me.sorihiko.dango.fabric.DangoMusicFabricCommon"],
                         self.metadata["entrypoints"].get("main"))
        self.assertEqual(["me.sorihiko.dango.fabric.DangoMusicFabric"],
                         self.metadata["entrypoints"]["client"])

    def test_common_entry_only_registers_common_networking(self):
        self.assertIn("implements ModInitializer", self.common)
        self.assertIn("void onInitialize()", self.common)
        self.assertIn("PartyNetwork.register();", self.common)
        self.assertNotRegex(self.common, r"ModernDango|ModernKeyBindings|net\.minecraft\.client|registerClient")

    def test_client_entry_registers_client_networking_only(self):
        self.assertIn("PartyNetwork.registerClient();", self.client)
        self.assertNotIn("PartyNetwork.register();", self.client)
        self.assertIn("ModernDango.start();", self.client)

    def test_common_network_body_has_no_client_api_calls(self):
        self.assertIn("private static final class Client", self.network)
        body = self.network.split("final class PartyNetwork", 1)[-1]
        body = body.split("private static final class Client", 1)[0]
        self.assertNotRegex(body, r"ClientPlayNetworking\.|ClientPlayConnectionEvents\.|Minecraft\.getInstance")
        self.assertIn("getEnvironmentType() == EnvType.CLIENT && Client.toServer(frame)", body)

    def test_server_lookup_tracks_lifecycle_and_clears_after_stop(self):
        self.assertIn("ServerLifecycleEvents.SERVER_STARTING.register", self.network)
        self.assertIn("currentServer = server", self.network)
        self.assertRegex(self.network, re.compile(
            r"ServerLifecycleEvents\.SERVER_STOPPED\.register\(server -> \{[^}]*currentServer = null;[^}]*PartyNet\.serverStopped\(\);", re.S))
        self.assertIn("MinecraftServer server = currentServer;", self.network)
        self.assertNotIn("getSingleplayerServer()", self.network)

    def test_client_callbacks_stay_in_client_helper(self):
        helper = self.network.split("private static final class Client", 1)
        self.assertEqual(2, len(helper))
        self.assertIn("ClientPlayNetworking.registerGlobalReceiver", helper[1])
        self.assertIn("ClientPlayConnectionEvents.DISCONNECT.register", helper[1])
        self.assertIn("ClientPlayNetworking.canSend", helper[1])
        self.assertIn("ClientPlayNetworking.send", helper[1])

    def test_rendering_mixins_remain_client_only(self):
        mixins = json.loads((MAIN / "resources/dangomusic.mixins.json").read_text())
        self.assertTrue(mixins["client"])
        self.assertFalse(mixins.get("mixins"))
        self.assertFalse(mixins.get("server"))


if __name__ == "__main__":
    unittest.main()
