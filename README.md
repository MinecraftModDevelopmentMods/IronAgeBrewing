# Iron Age Brewing (unreleased prototype)

This private prototype extracts brewing, distilling, and drinkware from the
unreleased Iron Age Furniture 1.0 donor. It requires the Iron Age Furniture
`0.5.0.110021` Phase 5 API candidate for Minecraft 1.10.2 Forge. No public
release or CurseForge project exists yet.

Build with Java 17 and the checked-in Gradle wrapper. Forge classes target
Java 8. The build defaults to the active sibling IAF110 development JAR
(`-PiafDeobfJar=<path>` overrides it). It verifies and maps the published
basePower 1.10.2 JAR (CurseForge project 1780140, file 9408450) for its
compile-only fluid API. Use `-PbasePowerJar=<path>` to supply those same
verified bytes locally. The API and its mod are not bundled. JEI and
Advantage are optional at runtime; IAF is required. Brewing accepts the
typed API from `basepower` or the original `poweradvantage` integration,
including its legacy fallback. Use separate run directories for them.

The public runtime, sources and Javadoc artifacts are produced by
`gradlew check build javadoc auditArtifacts`. A disposable local-server
client can use `-PjoinLocalServer=true`; no server URL is used by default.

The foudre, pot still, drinkware, fluids, recipes and JEI views live here.
Ordinary upright/side barrels and bottle racks live in IAF. Brewing registers
its existing container-conversion logic through IAF's vessel interaction API,
so glass bottles and drinkware can use those barrels without a core dependency
on Brewing. Bottle serving sizes remain owned by this addon.
Unreleased 1.0 IAF block/item IDs are remapped to `ironagebrewing` when
loading a test save. The old fluid names and exact vessel NBT are retained;
IAF 0.5 preserves their Forge default-fluid ownership during pre-init.
Do not open a 1.0 donor save without a copy, and do not treat these
unreleased donor IDs as Phase 4 published identities.
