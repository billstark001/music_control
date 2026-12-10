package com.github.charlyb01.music_control.client;

import com.github.charlyb01.music_control.api.EmptyBehavior;
import com.github.charlyb01.music_control.api.ParentMix;
import com.github.charlyb01.music_control.categories.Music;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MusicVersionProfileTest {
    @Test
    void loadsTheProfileForTheActiveBuildTarget() {
        MusicVersionProfile profile = MusicVersionProfile.current();

        assertEquals(System.getProperty("music_control.minecraft_target"), profile.minecraftVersion());
        for (MusicVersionProfile.Event event : MusicVersionProfile.Event.values()) {
            assertNotNull(profile.event(event));
            assertTrue(profile.nodes().containsKey(profile.event(event)));
        }
    }

    @Test
    void everyBiomeBindingTargetsADeclaredNode() {
        MusicVersionProfile profile = MusicVersionProfile.current();

        assertFalse(profile.biomeBindings().isEmpty());
        profile.biomeBindings().forEach((biome, node) -> {
            assertTrue(profile.nodes().containsKey(node));
            assertTrue(profile.biomesForEvent(node).contains(biome));
            assertTrue(profile.isSyntheticEvent(node));
        });
    }

    @Test
    void paleGardenUsesTheOnlyImplicitDefaultAndDeepDarkIsNotHardCoded() {
        MusicVersionProfile profile = MusicVersionProfile.current();
        Identifier paleGardenBiome = Identifier.parse("minecraft:pale_garden");
        Identifier paleGardenNode = profile.biomeBindings().get(paleGardenBiome);

        assertEquals(Identifier.parse("minecraft:music.overworld.pale_garden"), paleGardenNode);
        assertEquals(ParentMix.EXCLUSIVE, profile.nodes().get(paleGardenNode).options().parentMix());
        assertEquals(EmptyBehavior.VANILLA, profile.nodes().get(paleGardenNode).options().whenEmpty());
        assertTrue(profile.nodes().get(paleGardenNode).parents().isEmpty());
        assertNull(profile.biomeBindings().get(Identifier.parse("minecraft:deep_dark")));
    }

    @Test
    void modelsBuiltInConditionsAsProportionalNodes() {
        MusicVersionProfile profile = MusicVersionProfile.current();

        assertEquals(ParentMix.PROPORTIONAL,
                profile.nodes().get(profile.event(MusicVersionProfile.Event.PLAYER_FLYING))
                        .options().parentMix());
        assertEquals(profile.event(MusicVersionProfile.Event.NETHER),
                profile.dimensionBindings().get(Identifier.parse("minecraft:the_nether")));
    }

    @Test
    void definesEveryPortableParentAndKeepsTheNativeTaigaParentHidden() {
        MusicVersionProfile profile = MusicVersionProfile.current();
        Identifier oldGrowth = Identifier.parse("minecraft:music.overworld.old_growth_taiga");

        assertTrue(profile.isHidden(oldGrowth));
        assertTrue(profile.portableEvents().get(oldGrowth).includeBase());
        assertFalse(profile.portableMembers(oldGrowth).isEmpty());
        profile.portableEvents().keySet().forEach(parent -> {
            assertTrue(profile.nodes().containsKey(parent));
            assertFalse(profile.portableMembers(parent).isEmpty());
        });
    }

    @Test
    void minecraft263AndLaterAddDappledForestAsAnEditableForestChild() {
        MusicVersionProfile profile = MusicVersionProfile.current();
        Identifier dappledBiome = Identifier.parse("minecraft:dappled_forest");
        Identifier dappledNode = Identifier.parse("minecraft:music.overworld.dappled_forest");
        Identifier forestNode = Identifier.parse("minecraft:music.overworld.forest");

        if ("26.3".equals(profile.minecraftVersion()) || "26.4".equals(profile.minecraftVersion())) {
            assertEquals(dappledNode, profile.biomeBindings().get(dappledBiome));
            assertTrue(profile.nodes().get(dappledNode).parents().contains(forestNode));
            assertTrue(profile.portableMembers(forestNode).contains(dappledNode));
        } else {
            assertNull(profile.biomeBindings().get(dappledBiome));
            assertFalse(profile.nodes().containsKey(dappledNode));
        }
    }

    @Test
    void minecraft264AddsEditableIceCavesWhilePreservingNativeMusicByDefault() {
        MusicVersionProfile profile = MusicVersionProfile.current();
        Identifier iceBiome = Identifier.parse("minecraft:ice_caves");
        Identifier iceNode = Identifier.parse("minecraft:music.overworld.ice_caves");
        Identifier nativeEvent = Identifier.parse("minecraft:music.overworld.sulfur_caves");

        if (!"26.4".equals(profile.minecraftVersion())) {
            assertNull(profile.biomeBindings().get(iceBiome));
            assertFalse(profile.nodes().containsKey(iceNode));
            return;
        }

        assertEquals(iceNode, profile.biomeBindings().get(iceBiome));
        assertTrue(profile.isSyntheticEvent(iceNode));
        assertFalse(profile.isSyntheticEvent(nativeEvent));
        assertEquals(Set.of(nativeEvent), profile.nodes().get(iceNode).parents());
        assertTrue(profile.portableEvents().get(nativeEvent).includeBase());
        assertEquals(Set.of(iceNode), profile.portableMembers(nativeEvent));

        MusicGraphSnapshot.Builder builder = new MusicGraphSnapshot.Builder();
        profile.nodes().forEach((id, node) -> builder.putNode(id, node.options(), node.parents()));
        profile.biomeBindings().forEach(builder::bindBiome);
        MusicGraphSnapshot graph = builder.build();
        Music nativeTrack = new Music(Identifier.parse("minecraft:music/game/an_ordinary_day"));
        MusicGraphSnapshot.PoolSelection selection = graph.resolvePool(
                graph.nodeForBiome(iceBiome), Set.of(nativeTrack), RandomSource.create(42));

        assertTrue(selection.vanilla());
        assertFalse(selection.silent());
        assertEquals(Set.of(nativeTrack), selection.pool());
    }
}
