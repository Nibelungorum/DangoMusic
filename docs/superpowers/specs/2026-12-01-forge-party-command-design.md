# Forge 1.20.1 party command design

Approved in conversation: use the client dispatch fix, with no automatic room switching.

## Scope

- Only the Forge 1.20.1 adapter and its build/resources change. Shared core, NeoForge and Fabric remain unchanged.
- A client-only mixin intercepts `ClientPacketListener.sendUnsignedCommand` for the exact `dangomusic join ` command prefix (no leading slash at this API boundary).
- The interceptor calls Forge's existing `ClientCommandHandler.runCommand` and returns true only if it handles the command. Other commands retain vanilla behavior and signed-argument restrictions.
- The mixin is listed under `client` and registered through the Forge jar manifest. Loom directly remaps its method selector to SRG; the final selector is `m_246979_(Ljava/lang/String;)Z`. No legacy annotation processor/refmap is used: its mapping service traverses unconfigured sibling Loom projects under configure-on-demand and fails during remap.

## Command feedback

- Clicking and typing use the same registered command callback.
- If `ListenParty.role != NONE`, show `你已经在一起听歌了: <current room>` in yellow, including for hosts. Do not leave, rejoin or switch rooms.
- Otherwise, preserve the existing busy guard and asynchronous `ListenParty.join` operation.
- Track only a command-originated request. On client ticks, wait for `busy == false`, then show `你已加入一起听歌` in green only if the requested room is current, the role is MEMBER, and the existing status is clear.
- Show success once, only to the local player. Clear pending feedback on failure or a changed/disconnected Minecraft connection. UI joins do not gain these command messages.

## Verification and delivery

- User explicitly requested compilation only: no automated tests, game/server launch, multiplayer checks or Maven publication.
- Compile/remap the Forge target; inspect the final manifest, client-only mixin list, directly mapped SRG selector and packaged feedback strings.
- Commit and normally push only `fix/forge-1.20.1-dedicated-party`; copy the final installable jar to the primary checkout's `build/libs/`.
- The client must be updated. The currently installed server jar can remain unchanged.
