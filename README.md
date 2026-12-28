# PIXY DUAL CLASH (Fabric, Minecraft 1.21.11)

**Status: not yet compiled or run in Minecraft.** The timeline/choreography code was compiled and simulated; the Minecraft-facing code was only syntax-checked. Expect possible compile or mixin errors on the first build.

## Build
Option A (GitHub): put these files (including `.github`) at the root of a new repository, open Actions, run `build`, download the `pixy-dual-clash-jar` artifact. Use the jar without `-sources`.

Option B (PC): install JDK 21 and Gradle 9.4 or newer, then run `gradle build`. The jar is in `build/libs/`.

## Install
Fabric Loader + Fabric API for 1.21.11. Put the jar in `mods/` on the server AND on every client that should see the fight (fighters must have it).

## Use (operator level 2)
    /dualclash attacker Pixy
    /dualclash defender Player2
    /dualclash viewer CameraAccount   (optional; toggles a recording spectator)
    /dualclash start
    /dualclash stop | status | reload | restore

Stand the two players 1-16 blocks apart on flat ground. They are moved 3.5 blocks apart. The lane needs about 4 blocks behind the attacker and 12 past the defender's start, with 4 blocks of headroom. `stop` returns both to where they were.

For recording: the HUD is replaced by letterbox bars during the camera sequence. A separate spectator viewer gets the same camera.

## Config: config/pixydualclash.json
animationSpeed, sceneSeconds (5 values), slowMotionFactor, slowMotionTicks, cameraDistance, cameraShake, cameraForFighters, shockwaveRadius, particleIntensity, knockbackDistance, finalKickStrength, sounds, groundCracks, destructiveMode (off), destructionRadius, autoRestore, restoreDelaySeconds, protectedBoxes ([[minX,minY,minZ,maxX,maxY,maxZ]]).

## Limits compared with the brief
- Vanilla arms and legs have no elbows or knees, so limbs stay straight.
- "Air distortion" is particle rings; real screen distortion needs custom shaders.
- Slow motion stretches the fight's own timeline. The rest of the world runs at normal speed.
- Fighters are drawn at scripted positions while their real hitboxes wait on the marks.
- Destroyed blocks are remembered in memory only. A server crash loses them, so back up the world before enabling destructiveMode.
- Claim/protection plugins are not detected; list areas in protectedBoxes.
- No custom textures or sounds: vanilla particles and sounds are used.
- Animations are keyframes in Choreography.java and camera shots are in Shots.java. No animation library is needed. Both need in-game visual tuning.

## Test checklist
Commands; both skins and armor animate; each of the five scenes; camera; defender stays down; stop and disconnect restore control; destructive mode restores.
