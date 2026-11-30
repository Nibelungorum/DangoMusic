# Upstream Sync and Three-Platform Party Features Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans inline, without subagent delegation. Steps use checkboxes for tracking.

**Goal:** Update and push NeoForge 1.21.1, Fabric 26.3 and Forge 1.20.1 feature branches, each containing server-hosted Listen Together and one-click clickable room invitations.

**Architecture:** Merge upstream into the existing NeoForge branch without rewriting history. Start new Fabric/Forge branches from the same upstream commit. Reuse the existing Platform/ModernPlatform sharing hook and PartyPage button; port only each loader's network, client-command and dedicated-server boundaries. Preserve the existing party protocol and fallback.

**Tech Stack:** Java 21 / NeoForge 21.1.238; Java 25 / Fabric 26.3; Java 17 target / Forge 1.20.1; Gradle; Git worktrees.

## Global Constraints

- Upstream snapshot: origin/main d6ddc6a (DangoMusic 1.7.6).
- Branches: fix/neoforge-1.21.1-dedicated-party, fix/fabric-26.3-dedicated-party, fix/forge-1.20.1-dedicated-party.
- Preserve original dirty files with a stash, backup reference and external patch/archive; do not discard them.
- No force pushes, rebases, Maven publication, server startup, multiplayer tests or automated test execution. The user requested compilation only.
- Each branch contains only its platform adapter/build changes and the common sharing hook/UI.
- Invitations use an optional client-to-server channel and vanilla clickable system chat; `/dangomusic join <room>` is handled on the receiving client.

## Task 1: Backup, isolate and synchronize

- [x] Fetch origin and confirm it matches canonical upstream main.
- [x] Save tracked diff and untracked archive under /tmp/dangomusic-branch-sync-20261130; preserve stash at refs/backup/pre-platform-sync-20261130.
- [x] Release the original checkout with detached HEAD and create three isolated worktrees.
- [x] Merge origin/main into the existing NeoForge branch; apply common sharing patches to all three worktrees.
- [x] Restore NeoForge invitation/build/test sources only into NeoForge; restore Fabric dedicated-server sources only into Fabric.

## Task 2: Preserve and compile NeoForge

**Files:** existing root build.gradle; Platform.kt, ModernPlatform.kt, PartyPage.kt and zh_cn.tsv; NeoForge 1.21.1 DangoMusicNeoForge.java, PartyNetwork.java, PartyShare.java and existing test sources.

- [x] Review common share methods and the NeoForge Invite payload/client command against the original saved patch.
- [x] Run JDK 21 / Gradle 8.14.5 `assemble --console=plain --max-workers=3`; no tests or publish tasks. Initial direct TLS downloads failed; retry with command-line local HTTP(S) proxy succeeded in 1m30s. Logs: /tmp/dangomusic-branch-sync-20261130/neoforge-build{,-retry}.log.
- [x] Check jar version/target metadata and git diff whitespace; commit the preserved features and configuration (707632f).

## Task 3: Fabric invitations and compilation

**Files:** common sharing files above; modern26/versions/26.3-fabric/src/main/java/me/sorihiko/dango/fabric/{DangoMusicFabric,PartyNetwork,PartyShare}.java and existing common entry/metadata.

- [x] Register `Invite(String roomCode)` on `dangomusic:party_invite` in serverboundPlay; validate `[A-Z0-9-]{1,8}` before broadcasting.
- [x] Implement server chat using a styled `ClickEvent.RunCommand("/dangomusic join " + roomCode)`.
- [x] Add client command registration via ClientCommandRegistrationCallback, calling ListenParty.INSTANCE.join; set ModernPlatform.INSTANCE.setPartyRoomSharer(PartyNetwork::share).
- [x] Keep share sending in nested Client and guard with EnvType.CLIENT plus ClientPlayNetworking.canSend(Invite.TYPE).
- [x] With JDK 25 / Gradle 9.7.1 run `:26.3-fabric:shadowJar --configure-on-demand --console=plain --max-workers=3`; metadata/diff reviewed and committed (0117683). Used a checksum-verified Gradle distribution after the wrapper download timed out. Fabric 26.3 names its helper `ClientCommands`, not the older `ClientCommandManager`; final compilation passed in 7s. Log: /tmp/dangomusic-branch-sync-20261130/fabric-build-final.log.

## Task 4: Forge dedicated server, invitations and compilation

**Files:** common sharing files above; modern/versions/1.20.1-forge/src/main/java/me/sorihiko/dango/forge/{DangoMusicForge,PartyNetwork,PartyShare}.java; target build configuration only if required to compile.

- [x] Call PartyNetwork.register() outside the physical-client initialization guard; isolate all client API/event signatures in nested Client.
- [x] Resolve server replies via ServerLifecycleHooks.getCurrentServer(), preserving the existing optional party channel.
- [x] Add a separate optional `party_invite` SimpleChannel so old servers with only the party channel do not receive unknown message IDs.
- [x] Validate room codes and broadcast the existing clickable invite on the server thread; use RegisterClientCommandsEvent to join on the client.
- [x] Set the ModernPlatform sharing hook in client initialization. Preserve optional-channel behavior for peers without the mod.
- [x] With JDK 21 and Java 17 output, compile only Forge 1.20.1 using `bash modern/gradlew -p modern :1.20.1-forge:remapJar --configure-on-demand --console=plain --max-workers=3`. The original build succeeded in 12m40s; no build-script rewrite was needed. Final metadata/diff reviewed and committed (92dc324); class major 61. No tests or publish tasks. Log: /tmp/dangomusic-branch-sync-20261130/forge-build.log.

## Task 5: Push and restore primary checkout

- [x] Review all branch changes against origin/main; confirm platform boundaries and that upstream is an ancestor.
- [ ] Push exactly the three approved branch names to origin using normal non-force pushes.
- [ ] Confirm remote heads match local heads with git ls-remote; restore the original checkout to updated NeoForge (keep backup stash/reference).
- [ ] Report commit IDs, branch URLs, compile results and jar locations. Explicitly state that runtime/automated tests were not run.
