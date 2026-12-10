# Extended Build Height

Raises the Minecraft **1.12.2** (Forge) build limit from 256 to up to **512** blocks, and is built so that other mods
keep working.

It is a clean-room alternative to Cubic Chunks: a new design written from the vanilla game's behaviour, with no Cubic
Chunks code. Cubic Chunks replaces the world's storage model (cubes instead of columns), its generator, its lighting,
its networking and its renderer. Every mod that touches any of those then needs a compatibility patch. This mod makes
the column taller and changes nothing else.

| | Cubic Chunks | Extended Build Height |
|---|---|---|
| World model | 16³ cubes, loaded independently | Vanilla chunk columns, just taller |
| Height | Effectively unlimited, negative Y | 256–512 blocks, starting at y=0 |
| Section indexing | Custom cube API | Vanilla: `chunk.getBlockStorageArray()[y >> 4]` |
| World generation | Own generator pipeline | Vanilla and modded generators, untouched |
| Save format | Own region format | Vanilla Anvil, plus one extra NBT list per chunk |
| Removing the mod | World unreadable | World loads; only blocks above y=255 are lost |
| Renderer | Patches vanilla's | Embeddium Legacy (already height-aware) |
| How it patches | Many `@Overwrite`s and ASM | Small mixins that move a height bound; no overwrites, no ASM |

## How it works

* **Chunks** get more sections, still indexed by `y >> 4` from y=0. Code that loops over
  `getBlockStorageArray().length`, calls `world.getHeight()` or `world.isOutsideBuildHeight(pos)` just sees a taller
  world. Code that hard-codes 256 keeps working below 256 and simply does not use the space above it.
* **World generation is not touched.** Terrain is generated into vanilla's 256-high primer, so every generator, biome
  and structure mod produces exactly what it did before. The extra height is open sky. While a chunk is being
  *generated or populated*, `world.getHeight()` reports 256, so terrain generators that size their noise from it
  (Modern Beta's, for example) and ore and structure generators that scale with it behave exactly as without this
  mod. This is configurable.
* **Saving** writes the sections at y<256 to the vanilla `Sections` list, exactly as vanilla would. Everything above
  goes to an `ExtendedBuildHeightSections` list next to it, written by vanilla's own per-section code, so mods that
  change that format (block-ID extenders) still apply. A world opened without the mod, or by an external tool, loads
  normally.
* **Networking** keeps vanilla's packet layout. A full chunk packet's 32-bit section mask simply has more bits set.
  Individual block changes at y≥256 can't be packed into vanilla's 8-bit-y batch format, so they are sent as single
  block updates, or as a partial chunk packet when there are many.
* **Rendering** is done by [Embeddium Legacy](https://github.com/Michael-Sebero/Embeddium-Legacy), which replaces
  vanilla's chunk renderer. Vanilla's renderer is fixed at 16 sections, and patching it was a big source of
  incompatibility for earlier tall-world mods, so this mod does not touch it at all. Embeddium Legacy sizes its section
  grid from `world.getHeight()` and skips empty sections, so the empty space above the terrain costs almost nothing
  to render.

### Why 512 and not more

Every per-section bitmask vanilla keeps (chunk packets, chunk reading, dirty-section tracking) is a 32-bit `int` built
with `1 << sectionY`. 32 sections is 512 blocks. Going further would mean replacing those code paths outright instead of
moving their bounds, which is the approach that makes tall-world mods break other mods.

### Why not below y=0

Mods index sections with `y >> 4` everywhere. Shifting that index to make room for negative Y would break every one of
them.

## Requirements

* Minecraft 1.12.2, Forge 14.23.5.2860+
* [MixinBooter](https://github.com/CleanroomMC/MixinBooter) 10.5+
* Embeddium Legacy, on the client. It must include the change that sizes its section grid from `world.getHeight()`
  (`VintageRenderSectionManager.create`); older builds only render up to y=255. Dedicated servers do not need it.

## Multiplayer

The mod is needed on both sides. The server's height is sent to each client before the world loads, so a client always
uses the server's value. A client without the mod is refused, because it would misread chunk data. A client *with*
the mod can still join servers without it and simply stays at 256.

## Configuration

`config/extendedbuildheight.cfg` (read at startup; a restart is needed after changing it):

| Option | Default | |
|---|---|---|
| `buildHeight` | `512` | Height in blocks, 256–512, rounded up to a multiple of 16. Applies to every dimension. |
| `vanillaHeightForWorldGen` | `true` | Report 256 from `world.getHeight()` while chunks are being generated and populated. |

Lowering `buildHeight` later does not delete anything. Sections above the new limit stay in the save and are written
back unchanged until the limit is raised again.

A dedicated server's `max-build-height` in `server.properties` is respected if it is set *below* 256. Vanilla clamps
anything higher to 256, which this mod treats as "use `buildHeight`".

## For mod developers

Usually nothing is needed: use `world.getHeight()`, `world.isOutsideBuildHeight(pos)` and
`chunk.getBlockStorageArray().length` instead of 256 and 16. If you need the real limit even during population, call
`com.michaelsebero.extendedbuildheight.api.BuildHeight.getBuildHeight(world)`.

`world.getActualHeight()` is deliberately unchanged (256, or 128 in the Nether). Vanilla and many mods use it for
generation ranges and portal searches.

## Building and testing

Gradle needs a modern JDK; the mod itself compiles to Java 8.

```bash
JAVA_HOME=/path/to/jdk-21-or-newer ./gradlew build
```

`build/libs` gets the release jar and a `-dev` jar. The build runs the unit tests (section storage and limits).

An end-to-end check runs in a dev client. Put Embeddium Legacy's `-dev` jar in `libs/` first, because its dev helper
opens the test world. Run the build phase, then the verify phase on the same save:

```bash
./gradlew runClient -PselfTest=build
./gradlew runClient -PselfTest=verify
```

The build phase places a tower, a lit platform, a chest and command-placed blocks up to y=511. It checks them on the
server and on the client after the network round trip, checks lighting, height maps and the saved NBT layout, then
takes a screenshot (`run/screenshots`) and exits. The verify phase checks that everything came back from disk. Each
phase logs one `SELFTEST PASS` or `SELFTEST FAIL` line. Dev runs also apply every mixin at startup
(`-Dextendedbuildheight.audit=true`), so a broken injection point fails immediately; the same flag works in a real
modpack for diagnosing conflicts.

## Known limitations

* Lighting-engine replacements (e.g. Alfheim, Phosphor ports) that hard-code 16 sections have not been tested.
* Mods that assume exactly 16 sections per chunk (for example, by copying `getBlockStorageArray()` into a 16-element
  array) can fail on chunks that have blocks above y=255. Mods that hard-code y<256 checks just ignore that space.
* The Nether and the End use the same height as the Overworld.
