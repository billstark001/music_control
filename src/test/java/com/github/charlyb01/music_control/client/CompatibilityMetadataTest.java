package com.github.charlyb01.music_control.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatibilityMetadataTest {
    @Test
    void libGuiRejectsTheBrokenUpstreamJanksonButAllowsLaterVersions() throws Exception {
        if (!"26.4".equals(System.getProperty("music_control.minecraft_target"))) return;
        var resources = getClass().getClassLoader().getResources("fabric.mod.json");
        VersionPredicate jankson = null;
        while (resources.hasMoreElements()) {
            try (var reader = new InputStreamReader(resources.nextElement().openStream(), StandardCharsets.UTF_8)) {
                JsonObject metadata = JsonParser.parseReader(reader).getAsJsonObject();
                if ("libgui".equals(metadata.get("id").getAsString())) {
                    jankson = VersionPredicate.parse(
                            metadata.getAsJsonObject("depends").get("jankson").getAsString());
                    break;
                }
            }
        }
        assertNotNull(jankson);
        assertFalse(jankson.test(Version.parse("14.0.0+j1.2.3")));
        assertTrue(jankson.test(Version.parse("14.0.1+26.4-musiccontrol.1")));
        assertTrue(jankson.test(Version.parse("15.0.0")));
    }

    @Test
    void runtimeRangeAcceptsPatchesAndOnlyStopsAtKnownApiBreaks() throws Exception {
        String target = System.getProperty("music_control.minecraft_target");
        try (var stream = getClass().getResourceAsStream("/fabric.mod.json")) {
            assertNotNull(stream);
            JsonObject metadata = JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("music_control", metadata.get("id").getAsString());
            VersionPredicate predicate = VersionPredicate.parse(
                    metadata.getAsJsonObject("depends").get("minecraft").getAsString());

            assertTrue(predicate.test(Version.parse(target)));
            String nextPatch = Map.of("1.21.11", "1.21.12", "26.1.2", "26.1.3",
                    "26.2", "26.2.1", "26.3", "26.3.1", "26.4", "26.4.1").get(target);
            assertTrue(predicate.test(Version.parse(nextPatch)));

            String knownBreak = Map.of("1.21.11", "26.1", "26.1.2", "26.2",
                    "26.2", "26.3", "26.3", "26.4").get(target);
            if (knownBreak != null) {
                assertFalse(predicate.test(Version.parse(knownBreak + "-rc.1")));
                assertFalse(predicate.test(Version.parse(knownBreak)));
            } else {
                assertTrue(predicate.test(Version.parse("26.4.1-rc-1")));
                assertTrue(predicate.test(Version.parse("27.1")));
            }
        }
    }
}
