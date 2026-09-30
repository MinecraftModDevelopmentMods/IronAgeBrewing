# Iron Age Brewing (unreleased prototype)

This private prototype extracts brewing, distilling, and drinkware from the
unreleased Iron Age Furniture 1.0 donor. It requires the Iron Age Furniture
`0.5.0.110021` Phase 5 API candidate for Minecraft 1.10.2 Forge. No public
release or CurseForge project exists yet.

Build with Java 17 and the checked-in Gradle wrapper. Forge classes target
Java 8. The development classpath expects sibling IAF 0.5 and Power
Advantage deobfuscated JARs; override their locations with
`-PiafDeobfJar=<path>` and `-PpowerAdvantageDeobfJar=<path>`. They are
compile-only and never shipped inside Brewing. JEI and Power Advantage are
optional at runtime; IAF is required.

The public runtime, sources and Javadoc artifacts are produced by
`gradlew check build javadoc auditArtifacts`. A disposable local-server
client can use `-PjoinLocalServer=true`; no server URL is used by default.

The foudre, pot still, drinkware, fluids, recipes and JEI views live here.
Unreleased 1.0 IAF block/item IDs are remapped to `ironagebrewing` when
loading a test save. The old fluid names and exact vessel NBT are retained;
IAF 0.5 preserves their Forge default-fluid ownership during pre-init.
Do not open a 1.0 donor save without a copy, and do not treat these
unreleased donor IDs as Phase 4 published identities.
