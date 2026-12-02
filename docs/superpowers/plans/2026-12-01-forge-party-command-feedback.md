# Forge Party Command Dispatch and Feedback Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking. Execute directly; no delegation was requested.

**Goal:** Make Forge 1.20.1 clickable party invitations execute locally and report existing-room/success feedback to the player.

**Architecture:** Add a Forge-only client mixin to dispatch this mod's join command through Forge's existing command handler. Route the registered command through a client helper that checks existing membership and observes the existing asynchronous join state on client ticks. Do not modify shared party logic or protocol.

**Tech Stack:** Forge 47.3.0 / Minecraft 1.20.1, Java 17 bytecode, JDK 21, Architectury Loom 1.13.469, Gradle 9.2.1, Sponge Mixin.

## Global Constraints

- Follow the approved design in `docs/superpowers/specs/2026-12-01-forge-party-command-design.md`.
- Only the Forge 1.20.1 branch/adapter/build and these feature documents change.
- No tests, game/server launch, multiplayer checks, Maven publication, rebase or force push.
- Keep the primary checkout on its existing NeoForge branch; use the existing persistent Forge worktree.

---

### Task 1: Client-only click command dispatch

**Files:** Create under `modern/versions/1.20.1-forge/`:
- `build.gradle.kts`
- `src/main/resources/dangomusic-forge.mixins.json`
- `src/main/java/me/sorihiko/dango/forge/mixin/ClientPacketListenerMixin.java`

**Interface:** Intercept `sendUnsignedCommand(String): boolean` at HEAD. Pass the slashless command to `ClientCommandHandler.runCommand(String): boolean`; return true only for handled commands starting with `dangomusic join `.

- [x] Add the Forge subproject build configuration:

```kotlin
import net.fabricmc.loom.api.LoomGradleExtensionAPI

extensions.configure<LoomGradleExtensionAPI> {
    mixin {
        useLegacyMixinAp.set(false)
    }
}
tasks.withType<Jar>().configureEach {
    manifest.attributes["MixinConfigs"] = "dangomusic-forge.mixins.json"
}
```

- [x] Add the client-only mixin configuration:

```json
{
  "required": true,
  "minVersion": "0.8",
  "package": "me.sorihiko.dango.forge.mixin",
  "compatibilityLevel": "JAVA_17",
  "client": ["ClientPacketListenerMixin"],
  "injectors": {"defaultRequire": 1}
}
```

- [x] Implement the interceptor with `@Mixin(ClientPacketListener.class)`, `@Inject(method = "sendUnsignedCommand", at = @At("HEAD"), cancellable = true)` and a `CallbackInfoReturnable<Boolean>`:

```java
if (command.startsWith("dangomusic join ") && ClientCommandHandler.runCommand(command)) {
    callback.setReturnValue(true);
}
```

### Task 2: Command-only room feedback

**Files:** Under `modern/versions/1.20.1-forge/src/main/java/me/sorihiko/dango/forge/`:
- Create `PartyCommands.java`.
- Modify `DangoMusicForge.java` only inside its existing `Client` helper.

**Interfaces:** `PartyCommands.join(String roomCode): void`, `PartyCommands.tick(): void`. Existing `PartyShare.registerCommands` continues taking a `Consumer<String>`.

- [x] Implement `join`: get the local player; if already HOST/MEMBER, send a yellow local system message `你已经在一起听歌了: ` + `ListenParty.INSTANCE.getCode()` and return. Preserve the existing busy guard. Otherwise store `roomCode.trim().toUpperCase(Locale.ROOT)` and the current `ClientPacketListener`, then call the existing `ListenParty.INSTANCE.join(roomCode)`.
- [x] Implement `tick`: return if no pending request; clear pending state if no player or the connection differs; wait while `getBusy()` is true. Clear pending state after completion and send `你已加入一起听歌` with `ChatFormatting.GREEN` only when role is MEMBER, code matches the pending room and status is empty.
- [x] Wire the existing client entry:

```java
PartyShare.registerCommands(event.getDispatcher(), PartyCommands::join);
```

```java
if (event.phase == TickEvent.Phase.START) {
    ModernDango.tick();
    PartyCommands.tick();
}
```

### Task 3: Compilation and delivery

- [x] Run `git diff --check`; review client-only boundaries, duplicate-click behavior and exact message text/colors. Do not execute automated tests.
- [x] With JDK 21 and `JAVA_TOOL_OPTIONS=-XX:ActiveProcessorCount=4`, run:

```bash
bash modern/gradlew -p modern :1.20.1-forge:remapJar --offline --configure-on-demand --console=plain --max-workers=3
```

If a required artifact is absent from the cache, retry online using the already working per-command proxy JVM properties; do not edit global Gradle settings. Expected: `BUILD SUCCESSFUL` and the installable `DangoMusic-1.7.6+1.20.1-forge.jar`.

- [x] Inspect final manifest `MixinConfigs`, JSON `client` (no common `mixins` entry), directly mapped SRG selector for `sendUnsignedCommand`, Java 17 class major, packaged feedback strings and unchanged shared-core sources. Compilation/source inspection are not runtime verification.
Final delivery after the feature commit: normally push the approved Forge branch, verify remote/local HEAD equality, and copy the final jar to `/home/howxu/Projects/DangoMusic/build/libs/`. Keep NeoForge/Fabric branch refs unchanged.

## Execution evidence

- The first offline attempt lacked `fabric-mixin-compile-extensions:0.6.0`; an online retry fetched it and Java compilation passed.
- Legacy Mixin AP then failed in `MixinAPMappingService.createOptions` -> `GradleUtils.allLoomProjects` because sibling Loom projects were not initialized. Switched only this Forge subproject to Loom direct Mixin remapping; no root settings or sibling builds were changed.
- Ran target `clean` followed by `remapJar` offline to remove legacy generated refmap output. Final build: `BUILD SUCCESSFUL in 14s`, 15 tasks, no tests or publish tasks. Log: `/home/howxu/.cache/dangomusic-worktrees/forge-party-command-build-direct.log`.
- Final jar: manifest registers `dangomusic-forge.mixins.json`; only the client mixin is listed; the Inject selector is `m_246979_(Ljava/lang/String;)Z`; new classes have major 61; yellow/green message constants are present. No game/server or multiplayer verification was run.
