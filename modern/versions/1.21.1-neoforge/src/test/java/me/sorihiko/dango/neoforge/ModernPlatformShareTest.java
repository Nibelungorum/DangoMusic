package me.sorihiko.dango.neoforge;

import me.sorihiko.dango.modern.ModernPlatform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModernPlatformShareTest {
    @AfterEach
    void resetSharer() {
        ModernPlatform.INSTANCE.setPartyRoomSharer(null);
    }

    @Test
    void sharingIsUnavailableWithoutPlatformHandler() {
        ModernPlatform.INSTANCE.setPartyRoomSharer(null);

        assertFalse(ModernPlatform.INSTANCE.sharePartyRoom("D-ABCDE"));
    }

    @Test
    void sharingCapabilityRequiresPlatformHandler() {
        ModernPlatform.INSTANCE.setPartyRoomSharer(null);
        assertFalse(ModernPlatform.INSTANCE.getCanSharePartyRoom());

        ModernPlatform.INSTANCE.setPartyRoomSharer(code -> true);
        assertTrue(ModernPlatform.INSTANCE.getCanSharePartyRoom());
    }

    @Test
    void sharingDelegatesToInstalledPlatformHandler() {
        List<String> sent = new ArrayList<>();
        ModernPlatform.INSTANCE.setPartyRoomSharer(code -> {
            sent.add(code);
            return true;
        });

        assertTrue(ModernPlatform.INSTANCE.sharePartyRoom("D-ABCDE"));
        assertEquals(List.of("D-ABCDE"), sent);
    }
}
