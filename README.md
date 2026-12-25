# jlclientin

Injected payload for the `jldlc` Minecraft client. It is not loaded as a normal
Fabric mod; `jlinjector` attaches a small agent and loads this JAR inside an
isolated child `URLClassLoader` with the game's loader as parent.

## Build

```bash
gradle build --offline
```

The remapped payload is produced at `build/libs/jldlc-2.0.0.jar`. It should not
be left in a Minecraft `mods/` folder while using the injector (the injector and
its cleanup remove legacy `jldlc-*.jar` files there).

## Injected lifecycle

- `jldlc.payload.PayloadMain` is instantiated reflectively by the agent with
  `(AtomicReference<Runnable>, Runnable)`. It starts `Jldlc` and is used as the
  `Runnable` called by the injected Minecraft tick hook.
- All runtime threads, executors, shutdown hooks and tracked `ThreadLocal`s go
  through `jldlc.internal.Lifecycle`, with the payload loader as context
  classloader.
- Panic (`EmergencyShutdown.trigger`) runs, in order:
  1. clears the injected bridge reference,
  2. saves settings and disables all modules (`onDisable`),
  3. shuts down executors/threads and clears tracked `ThreadLocal`s,
  4. unregisters only payload-owned Fabric event listeners, HUD layers,
     renderers, textures and network handlers (other mods' handlers are kept and
     replaced HUD layers are restored to their previous versions),
  5. asks the agent to remove the transformer, restore Minecraft bytecode, clear
     references and close the payload `URLClassLoader`.

## Compatibility with other mods

The payload works alongside normal Fabric API hooks and other mods; cleanup is
scoped to classes loaded by the payload class loader, `jldlc:*` HUD layers/textures
and `jldlc_*` network handlers. Original HUD layers and entity-renderer providers
are preserved when taking over or unloading, and the payload avoids direct
`FabricLoader` API references where reflection/fallbacks are enough.
