# Iron Age Brewing

Iron Age Brewing adds foudres, pot stills, drinks and glassware to Iron Age
Furniture. For Brewing `0.1.2.110021` on Minecraft 1.10.2 Forge, install both
of these dependencies on the client and the server.

- [Iron Age Furniture](https://www.curseforge.com/minecraft/mc-mods/ironagefurniture/files) — any `0.5.x.110021` release
- [Sky's Furniture Core 0.1.0.110021](https://www.curseforge.com/minecraft/mc-mods/skysfurniturecore/files/10394577)

Brewing `0.1.0.110021` requires Furniture `0.5.0.110021` exactly. If you use
that build, update Brewing before installing a newer Furniture patch.

## Brewing with Biomes O' Plenty and Natura

Brewing detects Biomes O' Plenty and Natura independently. Neither needs
a separate brewing add-on. The wood settings only control the equipment variants.

With Biomes O' Plenty, try 32 filled honeycombs in a full foudre of water for
mead. Add 8 lavender to the same batch before sealing it for metheglin.
Wild rice makes rice wine, river cane and turnips make washes, and berries,
pears, peaches and persimmons make fruit drinks.

With Natura, use 64 barley in place of wheat for ale. The berries make wines,
potash apples make cider and saguaro fruit makes cactus fruit wine. With both
mods installed, 32 filled honeycombs and 32 barley make braggot.

The Pam's HarvestCraft add-on can supply ingredients for the same batches.
For example, you can brew metheglin with HarvestCraft honey and Biomes O' Plenty
lavender.

## Hanging an inn sign

Craft a Hanging Inn Sign with three iron ingots, a vanilla sign and two planks.
Leave the corners of the top row and the centre of the bottom row empty.

```text
  –     Iron     –
 Iron   Sign    Iron
Plank    –     Plank
```

Place the sign on the side of a solid block. Both faces show the same four
lines. Sneak-right-click it with an empty hand to edit the lettering again.

As the owner, right-click the sign with an empty hand to appoint the nearest
available adult villager. They put on an apron and take over the inn. Right-click
the sign again to dismiss them and restore their previous occupation and offers.
Breaking the sign also ends the job.

Right-click the innkeeper to trade. This works the same way with Minecraft
Comes Alive. The villager keeps their name and family, and their usual
conversation menu returns when you dismiss them.

Check the offer before selling the whole lot. The inn pays in whole emeralds
and returns the empty bottles and drinkware. Close the window to take back any
unsold drinks. One emerald buys eight bottles, four wine glasses or four clay mugs.

Both of you must be inside the inn to trade. By default its boundary extends
16 blocks horizontally and 8 vertically from the sign. Leave a clear route to
a spare bed nearby. From 10 pm (tick 16000) the keeper looks for a free bed
within that area, up to 16 blocks across and 8 above or below the sign.
They stop serving while asleep and wake at dawn. If they cannot reach a bed,
they stay available for trade.

Each inn has 32 emeralds to spend per Minecraft day by default. Change the
allowance and the inn boundaries in the Inns settings, or disable innkeepers
to use the signs purely for decoration.

## Building from source

Run `gradlew clean verifyReleaseCandidate` with Java 17. The Gradle wrapper
builds Java 8 bytecode and verifies the published Furniture and Core JARs
from MMD Maven against the SHA-256 values in `gradle.properties`. Furniture
`0.5.0.110021` is the compile target so the code still works with the oldest
supported Furniture release. Core publishes a separate development JAR.
The file to install is `build/libs/iron-age-brewing-0.1.2.110021.jar`.

For joint development, Furniture's Eclipse setup supplies `-PiafDeobfJar`
and `-PfurnitureCoreDeobfJar`. The release check rejects these overrides.

The build verifies and maps the published
basePower 1.10.2 JAR (CurseForge project 1780140, file 9408450) for its
compile-only fluid API. Use `-PbasePowerJar=<path>` to supply those same
verified bytes locally. The build also verifies Extra Utilities 2 1.9.9
(project 225561, file 2678371, override `-PextraUtilitiesJar=<path>`) for
its pipe API. For XNet connectors the build uses XNet 1.5.0 and McJtyLib
2.5.3. Supply the pinned files with `-PxnetJar=<path>` and
`-PmcjtylibJar=<path>` to skip downloading them. Refined Storage 1.2.5
and MCMultiPart 1.4.0 use `-PrefinedStorageJar=<path>` and
`-PmcmultipartJar=<path>`. The build also verifies CraftTweaker 3.0.26
(project 239197, file 2433444, override `-PcraftTweakerJar=<path>`).
These integrations and JEI are optional at runtime.
Brewing accepts the typed API from `basepower` or the original
`poweradvantage` integration,
including its legacy fallback. Use separate run directories for them.

## Custom recipes with CraftTweaker

Put a `.zs` file in the pack's `scripts` directory. Use CraftTweaker's
ordinary `recipes` methods for workbench recipes. For example, to make an
oak foudre from an oak barrel and a sign, replace its original recipe.

```zenscript
recipes.remove(<ironagebrewing:foudre_wood_ironage_oak>);
recipes.addShapeless(<ironagebrewing:foudre_wood_ironage_oak>,
    [<ironagefurniture:barrel_wood_ironage_oak>, <minecraft:sign>]);
```

The foudre and pot still have their own recipe lists. This example lets a
pack without HarvestCraft make mead from sugar and apples, then changes
the spirit produced by distilling mead.

```zenscript
import mods.ironagebrewing.Foudre;
import mods.ironagebrewing.PotStill;

Foudre.addRecipe("pack_apple_mead", <liquid:water>, <liquid:ironagefurniture_mead>,
    24000, [<minecraft:sugar> * 32, <minecraft:apple> * 16]);

PotStill.removeRecipe(<liquid:ironagefurniture_mead>);
PotStill.addRecipe(<liquid:ironagefurniture_mead>, <liquid:ironagefurniture_rum>);
```

* **Foudre.** Use a unique lowercase ID, input fluid, output drink or wash,
  brewing time in ticks and one to four ingredients. Water requires a full
  foudre. An infusion uses the input volume and remembers the base drink.
  The brewing speed setting applies to scripted recipes too.
* **Ingredients.** Items and ore dictionary entries such as
  `<ore:cropWheat> * 3` work together. Each requirement must fit in one
  stack. The vessel can collect that amount across several slots. Item
  transformers are unsupported.
* **Replacing recipes.** Run `Foudre.listRecipes();` in a script to list
  IDs in `minetweaker.log`. Use `Foudre.removeRecipe("ale");` before
  reusing an existing ID. The list includes recipes from installed add-ons.
* **Pot still.** Each input has one first-pass recipe. The output must
  be a registered spirit. The still controls yield and redistillation.
* **Fluids.** Use plain liquid names without amounts or tags. Existing
  drinks keep their `ironagefurniture_` fluid names for saved worlds.

Use `/mt reload` with idle vessels to apply an edit. Removing a script and
reloading restores the previous recipes. JEI updates when you join a world
and when the scripts reload.

## Fluid transfer

For a direct transfer, place the vessels first. Connect the lower rear outlet
of the source to the upper rear inlet of the receiver with ordinary fluid
pipes. Set the receiver's **Valve** to **Flood** and the source's to **Drain**.
Choose **Lock** to stop. A sealed foudre or an active still locks its valves.
The **Fill** and **Drain** buttons in the barrel panel only move fluid to or
from an adjacent barrel.

The outlet offers up to 1,000 mB every eight ticks and drains only the
amount the receiver accepts. Pipes can also pull through the open outlet.
Both vessels recognise Forge fluid capabilities and legacy fluid handlers
on the adjacent block.

With Extra Utilities 2, attach a **Transfer Node (Fluids)** to the source
outlet and put the first **Transfer Pipe** in the node's block. Extend the
pipe to the receiving inlet. The node collects fluid while the source is
set to **Drain**. Once collected, it can still reach a receiver set to
**Flood** even after you lock the source.

With XNet, attach a **Connector** or **Advanced Connector** directly to
each port. Keep the connector face towards the vessel enabled. On a
powered controller, enable a **Fluid** channel with the source set to
**EXT** and the destination set to **INS**. The controller transfers
fluid directly between the open valves.

With Refined Storage, attach an **Importer** to the outlet and an
**Exporter** to the inlet. Switch both to **Fluids** and connect them
to a powered network with fluid storage. Set the Exporter filter with
a bottle from the same batch. **Compare NBT** includes age and
distillation data. Closing an outlet stops the Importer, but fluid
already stored in the network can still reach an open inlet.

With Immersive Engineering 0.10-61, connect **Fluid Pipes** straight between
the vessels. An unpressurised connection moves up to 50 mB per offer.
Keep pumps out of drink lines. This version's Fluid Pump discards age and
distillation data when it sends a drink onwards. Brewing blocks tagged
fluids at a directly attached pump and allows plain fluids such as sugar
wash. It cannot detect a pump or a tank further along the line.

The build also produces separate sources and Javadoc archives. A local test
client can use `-PjoinLocalServer=true`; no server URL is used by default.

The foudre, pot still, drinkware, fluids, recipes and JEI views live here.

Settings are available under **Mods > Iron Age Brewing > Config** and saved in
`config/ironagebrewing.cfg`. Restart Minecraft after changing them. Under
**Brewing and drink values**, **Processing time (tenths)** defaults to `10`;
`1` makes brewing, ageing and distilling ten times faster. New ale batches then
take about two minutes. An existing batch retains its saved timer; opening and
resealing a foudre starts its brewing progress again with the new setting.

Ordinary upright/side barrels and bottle racks live in IAF. Brewing registers
its existing container-conversion logic through IAF's vessel interaction API,
so glass bottles and drinkware can use those barrels without a core dependency
on Brewing. Bottle serving sizes remain owned by this addon.
Unreleased 1.0 IAF block/item IDs are remapped to `ironagebrewing` when
loading a test save. The old fluid names and exact vessel NBT are retained;
IAF 0.5 preserves their Forge default-fluid ownership during pre-init.
Do not open a 1.0 donor save without a copy, and do not treat these
unreleased donor IDs as Phase 4 published identities.
