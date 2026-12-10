# LibGui port for Minecraft 26.4

Music Control rebuilds the sources of CottonMC's MIT-licensed LibGui
`18.0.1+26.3-rc-2` as `18.0.2+26.4-musiccontrol.1` for this target only.
Upstream source: https://github.com/CottonMC/LibGUI.

`gradle/libgui-compat.gradle` downloads the original binary and sources from the
configured Maven repository, checks their SHA-256 digests, applies the exact
replacements in `patches.json`, and compiles every upstream Java source against
Minecraft 26.4 and its Fabric API. It preserves the original assets, MIT license,
and nested libninepatch dependency. It also rebuilds the three Java sources of
Jankson-Fabric `14.0.0+j1.2.3` as `14.0.1+26.4-musiccontrol.1`, adapting the command
argument and rule-test registries. The pure-Java blue.endless Jankson 1.2.3 nested
JAR is retained unchanged. Jankson-Fabric source:
https://github.com/CottonMC/Jankson-Fabric.

The patches adapt GUI render extraction and pipelines, the Fabric HUD callback,
slot sections, button sounds, and integer clamping to the 26.4 APIs. The metadata
sets Minecraft 26.4 and Fabric rendering API 30.0.3 as minimum requirements.
It does not impose upper bounds on later versions whose APIs remain compatible.
The original dependency is used unchanged for older Minecraft targets.

The compatibility ports use distinct patch versions because Fabric ignores
`+build metadata` when comparing versions. LibGui requires Jankson `>=14.0.1`
so another mod's bundled original wrapper cannot replace the repaired one.
