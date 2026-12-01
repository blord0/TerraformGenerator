![Screenshot](https://imgur.com/R84KoN2.png)

[![Contributors][contributors-shield]][contributors-url]
[![Forks][forks-shield]][forks-url]
[![Stargazers][stars-shield]][stars-url]
[![Issues][issues-shield]][issues-url]



# What I (blord) changed
Hello, I wanted to change some stuff that wasn't able to be edited in the config.yml. Here is a list of everything I changed.

Biomes now blend better and are a lot less blocky-looking on maps. The picture below has `dithering: 0.08`, `biomesection-bitshifts: 7`, `temperature-frequency: 0.008` and `moisture-frequency: 0.008` as the main changes
![Better biomes](better_biomes.png)

Biomes also form proper regions now instead of a patchwork. Before, every 128-block biome section picked its biome at random, so biomes rarely got bigger than one section. Now neighbouring sections that share a climate agree on a biome, so you get large forests, cherry groves, taigas etc. with natural borders. The average region width is `biome.region-size` (in biome sections, default `5`). Setting it to `1` switches back to the original biome layout completely (no regions, no climate warping, original border shapes), so an existing world can keep generating without seams as long as its other `biome.*` settings are also left at their old values and `biome.hotbarren-mountain-rarity` is `0`. Worlds made with earlier builds of this fork can't be continued without seams, since no setting reproduces those builds' biome layout. Oceans and mountains are grouped into proper seas and mountain ranges instead of lots of tiny ponds and peaks, using `biome.oceanic-frequency: 0.05` and `biome.mountainous-frequency: 0.05` (were `0.11` and `0.1`). The amount of ocean and mountains is the same, just grouped together. Mountains in hot barren climates (desert, badlands) are very rare, set by `biome.hotbarren-mountain-rarity` (`0` to `0.95`, default `0.7`, roughly 100x rarer than elsewhere; `0` makes them as common as anywhere else)

Biome borders no longer follow the section grid. Every nearby section votes for its biome with a smooth falloff and the biome with the most votes wins, so sections of the same biome merge seamlessly and borders bend around organically instead of showing straight seams, clipped circles or speckled edges. `biome.dithering` now controls how rough those borders are (fraction of a section's width, default `0.08`; `0` gives smooth borders). Large structures are picked for the biome that actually generates where they get built, so a neighbouring biome reaching over a section's centre can't end up with the wrong structure in it. With `biome.region-size: 1` the old borders are kept exactly

Added a new Cherry Mountains biome, which is gentle cherry-covered hills (same height as Birch Mountains so the trees can actually cover the slopes) with pink petals, cherry trees, mossy boulders and the same colours as the Cherry Grove. It spawns in cold climates alongside Birch Mountains, and how common each one is is set by `biome.cherrymountains.weight` (default `1`) and `biome.birchmountains.weight` (now default `2`, was `1`). If you're updating and already have a `config.yml`, Birch keeps its old weight of `1`, so it's 50/50 unless you change Birch to `2`. Set `biome.cherrymountains.weight` to `0` (and leave Birch at whatever it was) if you want an older world to keep generating without seams. See [CherryMountainsHandler.java](common/src/main/java/org/terraform/biome/mountainous/CherryMountainsHandler.java) if you want to change how it looks

Arched Cliffs now have climate-specific variants. Cherry Arched Cliffs use cherry trees and pink petals, Flower Forest Arched Cliffs have dense flowers and bushes, Red Rock Arched Cliffs use red sandstone and terracotta in hot, dry climates, Lush Arched Cliffs have moss and azalea-covered arches, Snowy Arched Cliffs have snow, spruce and hanging icicles, and Scarlet Arched Cliffs use autumn-red foliage in cold climates. The variants blend into neighbouring arches instead of leaving gaps, and their tops, shores, rivers and underside decorations are matched to their own biome. Their weights are configurable with `biome.cherryarchedcliffs.weight`, `biome.flowerarchedcliffs.weight`, `biome.redrockarchedcliffs.weight`, `biome.lusharchedcliffs.weight`, `biome.snowyarchedcliffs.weight` and `biome.scarletarchedcliffs.weight`. The normal Arched Cliffs weight is now `4`, while Cherry and Flower Forest together default to one custom variant for every two normal variants and are split evenly.

Added a new Blueshroom Islands biome, which is a glowing version of mushroom islands with blue grass and leaves, giant mushrooms made of warped stems and warped wart dotted with shroomlight, and warped roots, sprouts and fungi on the ground. Each mushroom island has a chance of being a Blueshroom Island instead, set by `biome.blueshroomisland.chance` (default `0.2`; `1` replaces every mushroom island). It's picked after the normal biome pick, so no other biome moves, and `0` generates exactly the same world as before. Mob spawns come from mushroom fields (mooshrooms, no hostiles), but on 1.21.1 and older patrols can still spawn there. The blue colours need custom biomes, without them it falls back to mushroom fields colours. See [BlueshroomIslandHandler.java](common/src/main/java/org/terraform/biome/ocean/BlueshroomIslandHandler.java) for the decorations

Added a new Blueshroom Caves biome, which is the underground version of Blueshroom Islands: much taller caverns than lush caves (around twice the height on average) with blue grass floors and ledges, giant warped mushrooms, smaller mushrooms and lamps, twisting vines, glow lichen and glow berries, lit almost entirely by visible blocks. Each lush cave (and large lush cave) has a `biome.cave.blueshroom-cluster.lush-replace-chance` (default `0.04`) chance to be a Blueshroom Cave instead, and `0` turns them off and leaves the world exactly as before. Mob spawns work the same as Blueshroom Islands. See [BlueshroomNoiseClusterPopulator.java](common/src/main/java/org/terraform/biome/cavepopulators/noisecluster/BlueshroomNoiseClusterPopulator.java) for the decorations and [BlueshroomCave.java](common/src/main/java/org/terraform/cave/BlueshroomCave.java) for the carving

Added seven rare biomes that swap in for part of a more common one, so they're exciting to stumble on. Blueshroom Arched Cliffs are Arched Cliffs in the Blueshroom style, with blue grass, small warped mushrooms on top and shroomlight, warped wart and glowing warped mushrooms under the arches. Dripstone Arched Cliffs are arches of dripstone, calcite and tuff with pointed dripstone hanging off them. Frozen Arched Cliffs replace Snowy Arched Cliffs with arches of packed, blue and clear ice, ice spikes and icicles. Snowy Cherry Grove is a Cherry Grove under snow, with snowy cherry leaves and pink petals poking through. Glow Reef is a denser Coral Reef lit from inside by sea lanterns, with seagrass, glowing sea pickle beds, glow lichen and herds of glow squid. Amethyst Caves line a crystalline cave like a geode (amethyst and budding amethyst, then calcite, then smooth basalt) with every size of bud and tinted glass crystals. Sculk-infested Dripstone is a dripstone cave with sculk, veins, sensors and the odd catalyst spreading over it (no shriekers, so no wardens). Their chances are `biome.blueshroomarchedcliffs.chance`, `biome.dripstonearchedcliffs.chance`, `biome.frozenarchedcliffs.chance`, `biome.snowycherrygrove.chance`, `biome.glowreef.chance`, `biome.cave.amethyst-cluster.crystalline-replace-chance` and `biome.cave.sculk-dripstone-cluster.dripstone-replace-chance`. Like Blueshroom Islands, the surface ones are rolled once per biome region after the normal pick, so no other biome moves, and setting any of them to `0` leaves the world exactly as before. The surface ones can be found with `/terraform locatebiome`. Coral in all coral reefs (Glow Reef included) now thins out towards the edge of the reef instead of stopping abruptly, so reefs generate a little differently than before whatever the Glow Reef chance is. See [BlueshroomArchedCliffsHandler.java](common/src/main/java/org/terraform/biome/flat/BlueshroomArchedCliffsHandler.java), [GlowReefOceanHandler.java](common/src/main/java/org/terraform/biome/ocean/GlowReefOceanHandler.java) and [AmethystGeodeCavePopulator.java](common/src/main/java/org/terraform/biome/cavepopulators/cluster/AmethystGeodeCavePopulator.java) for examples

Villages are now bigger (and in my opinion a lot better). Village size (`structures.village.size`, default `300`) and density (`structures.village.density`, default `0.82`) are configurable in `config.yml`. Village layout and shape are hardcoded, so go to [PlainsPathRecursiveSpawner.java](common/src/main/java/org/terraform/structure/village/plains/PlainsPathRecursiveSpawner.java) and [PlainsVillagePopulator.java](common/src/main/java/org/terraform/structure/village/plains/PlainsVillagePopulator.java) to modify the values. Some documentation has been done, but trial and error (or claude) will help a lot for fine-tuning. The log line for every building in a village is now off by default, turn it back on with `structures.village.log-rooms` if you need it for debugging

World generation is also around 10% faster overall from a few optimisations (cheaper noise and cave lookups, quicker ground height checks and faster village planning), without changing what actually generates

The same seed now generates the same world every time, like vanilla. Before, a lot of the generation used unseeded randomness, so trees, villages, caves, structures and animals came out different every time a seed was generated (or a chunk was regenerated with `//regen`). Everything is now seeded from the world seed and where it's being generated, see [GenerationRandom.java](common/src/main/java/org/terraform/utils/GenerationRandom.java). Like vanilla, things that overlap across chunk borders (mainly big tree canopies and village buildings) can still come out slightly different depending on the order chunks generate in, e.g. exploring in a different direction or using more chunk worker threads. Terrain isn't affected, so existing worlds won't get seams, but newly generated chunks in an old world will have different trees and decorations than they would have before

Fixed two bugs from the original plugin that left caves undecorated: the larger carved tunnels in half of every chunk counted as solid rock, and chunks that got dropped from the cache before being decorated lost their cave map, so none of their caves were decorated at all. Dripstone and crystalline cave clusters also set their cave biome over exactly the area they decorate, and it no longer depends on chunk generation order

Villages can now also spawn in desert, badlands, snowy taiga, snowy wasteland, jungle and dappled forest. See [VillagePopulator.java](common/src/main/java/org/terraform/structure/village/VillagePopulator.java) if you want to add/remove biomes yourself. Stone bricks and cobblestone in the buildings now swap per biome, so desert gets sandstone and badlands gets red sandstone. Handled in the new [StoneUtils.java](common/src/main/java/org/terraform/utils/StoneUtils.java). Dappled forest villages are built from poplar, or birch on versions without it.

Ore veins now come out whole. A bug in the original plugin cut off most of every vein, and all veins of an ore rolled the same size, so veins are now bigger and vary in size. To keep the amount of ore about the same there are fewer of them, set by `ore.<ore>.max-veins` in `config.yml`. It replaces `ore.<ore>.max-vein-count`, and an old config's counts are scaled over automatically, so ores you turned off or made rarer stay that way. Newly generated chunks in an old world will have their ores in different places

Blocks that end up in chunks that haven't generated yet (like the far side of a big tree) are now kept when the server stops or the world unloads, in `terraformgenerator-pending-blocks.txt` and `terraformgenerator-pending-physics.txt` in the world's folder. Before, they were lost and left things cut off at chunk borders. They're still lost if the server crashes or a world is unloaded without saving, and a few can be if it stops or unloads while chunks are generating. See [PendingChanges.java](common/src/main/java/org/terraform/coregen/bukkit/PendingChanges.java)

Fixed a bunch of smaller bugs from the original plugin: dripstone and crystalline cave clusters no longer sit on a visible grid, lush, sulfur and blueshroom cave biomes no longer depend on the order chunks generate in, `heightmap.land-height-amplifier` now multiplies the height above sea level (`2` is twice as high, `1` is unchanged), small corals and cave clusters are no longer missing in places, several worlds with different seeds no longer share cliff and ore shapes, `/terra locate` and `/terra locatebiome` give up instead of searching forever, large structures no longer lose the part in a chunk now and then, leaves in villages don't decay, Shattered Savanna, bog rivers, badlands and trees no longer share noise with something else (so they don't depend on what generated first), a world that's deleted and made again with another seed doesn't get the old one's biomes, schematics saved on 26.x can be loaded, ancient city rooms are as high as they were meant to be, the rooms connecting mineshaft and catacomb levels have the right shape, explorer maps show the land and water that's really there, trees generating at the same time no longer mix up each other's leaves, schematics place their blocks in the same order every time, `structures.catacombs.max-levels` is respected, strongholds can't be located when they're turned off, `/terra locatebiome` (for rivers and beaches) and `/terra locatecavebiome` look at the whole area instead of only its diagonals, and `/place structure` no longer crashes on 1.21.9 and up. `structures.technical.megachunk.max-structures-per-megachunk` now actually does something, and badlands mines have their own `structures.badlands-mine.spawnratio` instead of following mineshafts

Caves now link up into one big interconnected network instead of separate disconnected pockets, using a new thin winding tunnel type (`SpaghettiCave`) that threads between the existing caves, similar to vanilla. Tunable in `config.yml` under `caves.spaghetti.frequency` and `caves.spaghetti.thickness`, and `caves.structure-suppression-threshold` still shrinks caves near large structures so they don't cut into them.

Neither sulfur, dripstone, lush, blueshroom nor crystalline caves show up with `/terra locatebiome` since they're painted onto cave interiors rather than being real biomes, so I added `/terra locatecavebiome <sulfur|dripstone|lush|blueshroom|crystalline|deep_dark>` (alias `lcb`) to point you towards a nearby candidate spot instead. Dripstone/crystalline/deep_dark are still a rough estimate, but sulfur, lush and blueshroom now actually generate the candidate chunk and check the real biome data before reporting it back, so those are guaranteed accurate (just a bit slower)

Custom stalactites/stalagmites built out of regular blocks (cobbled deepslate wall, cobblestone wall, sandstone wall, ice, etc) can now be turned on/off with `feature_toggle.stalactites`, without touching `cavedecorators`/`decorations` or losing walls/loot/furniture with them. Real pointed dripstone and sulfur spikes are unaffected by this

| New Biome | Contested Biome | Chance to replace % |
| ------- | ------- | -------- |
| Blueshroom Islands | Mushroom Islands | 20% |
| Blueshroom Caves | Lush Caves (and large lush caves) | 4% |
| Cherry Mountains | Cold mountains (Birch Mountains) | 33% |
| Cherry Arched Cliffs | Transition flat land (Plains, Meadow, Elevated Plains, Gorge, Petrified Cliffs, Arched Cliffs) | 2.8% |
| Flower Forest Arched Cliffs | Transition flat land (Plains, Meadow, Elevated Plains, Gorge, Petrified Cliffs, Arched Cliffs) | 2.8% |
| Red Rock Arched Cliffs | Hot barren flat land (Desert, Badlands) | 12.5% |
| Lush Arched Cliffs | Humid flat land (Forest, Flower Forest, Jungle, Sparse Jungle, Bamboo Forest, Dark Forest, Swamp, Mangrove) | 4.7% |
| Snowy Arched Cliffs | Snowy flat land (Snowy Taiga, Snowy Wasteland, Ice Spikes) | 7.7% |
| Scarlet Arched Cliffs | Cold flat land (Eroded Plains, Scarlet Forest, Cherry Grove, Taiga, Dappled Forest) | 4.5% |
| Blueshroom Arched Cliffs | Arched Cliffs | 6% |
| Dripstone Arched Cliffs | Arched Cliffs | 5.6% |
| Frozen Arched Cliffs | Snowy Arched Cliffs | 15% |
| Snowy Cherry Grove | Cherry Grove | 8% |
| Glow Reef | Coral Reef Ocean | 10% |
| Amethyst Caves | Crystalline Caves | 6% |
| Sculk-infested Dripstone | Dripstone Caves | 5% |


<!-- TABLE OF CONTENTS -->
# Table of Contents

<details open="open">
  <summary>Table of Contents</summary>
  <ol>
    <li><a href="#building">Building</a></li>
    <li><a href="#support">Support</a></li>
    <li><a href="#about">About Project & Wiki</a></li>
    <li><a href="#getting-started">Getting started</a></li>
    <li><a href="#images">Images</a></li>
    <li><a href="#known-bugs">Known-Bugs</a>
    <ul>
        <li><a href="#sort-of-resolved">Sort of resolved</a></li>
    </ul>
    </li>
  </ol>
</details>

<h2 name="building">Building</h2>

```bash
git clone https://github.com/Hex27/TerraformGenerator.git
cd TerraformGenerator
gradlew buildProj:shadowJar
```

The jar at `buildProj/build/libs/TerraformGenerator{some version}.jar` is the plugin.

As for version 24.0.0, for Minecraft 1.21.9 and up, this command will only build for paper.

To build for Spigot, you must:
1. Run BuildTools with --remapped for --rev 1.21.9 (and likely for every subsequent version)
2. Change the gradle command to `gradlew buildProj:shadowJar -PincludeSpigot=true`

If this gets too cumbersome, the buildscript may be changed to allow a flag for building just the latest version.

<h2 name="support">Support</h2>

Support Discord: https://discord.gg/yW7JcqM

<h2 name="about">About project & Wiki</h2>

Wiki: https://github.com/Hex27/TerraformGenerator/wiki/Configuration

TerraformGenerator is a world generator plugin that aims to provide an enhanced vanilla feel. As of now, it is in an
Alpha stage, meaning some core features are not implemented yet (a list of known issues and to-dos is at the bottom).
However, the world should be playable to an extent, though I will not recommend putting it on any production environment
that has strict requirements, because as of now, I am in mandatory National service, and support will be bottle-necked.

There are commands, but they are developer commands and only available via /op. Try not to use them unless you
understand what they do.

On another note, for 1.15.2, the version released on 23rd Feb 2020 is the recommended version, as it fixes an itchy
spigot issue. More details at the bottom under "bugs". 1.14.4 does not have this fix.

There is also support for Java 14, but be warned that it will spit some minor errors, because the plugin does some Java
illegal magic to get things done.

<h2 name="getting-started">Getting started</h2>

<h3>Step one: Install TerraformGenerator</h3>

Make sure that you have installed the latest version of [TerraformGenerator][spigot-tfg].  
To do that, stop your server and move the jar file to your server's `plugins` directory. Afterwards can you start your
server again.

<h3>Step two: Create the world</h3>
You can choose between two methods on how to generate the world with TerraformGenerator

<h4>Method One</h4>

1. Turn off the server if it is running
2. Open the `bukkit.yml` and add the following info to it.
   ```yaml
   # By default does this section not exist within the bukkit.yml
   # and you have to add it yourself.
   worlds:
       world: # Replace this with the World name you want to use.
           generator: TerraformGenerator
   ```
3. If present delete the folder of the world that you want TerraformGenerator to create.
4. Start your Server again.

<h4>Method two</h4>
This method requires the usage of a World Management plugin. *DO METHOD ONE FIRST.*
In this example are we using Multiverse-Core. TerraformGenerator *should* work with any other World Manager, but we
won't guarantee it!

Before creating the world, make sure it doesn't exist already. If it does will you need to delete it
using `/mvdelete <world>` followed by `/mvconfirm`.  
To create a world with TerraformGenerator, execute `/mvcreate <world> normal -g TerraformGenerator` where `<world>` is
the name of the world to create.

**Note:**  
There is a rare chance that the world might not get loaded with TerraformGenerator as the World Generator set. In those
cases could newly loaded chunks break the look of the world by being normal vanilla chunks. That may mean that you
haven't done method one. If you have, try doing method one alone without the world management plugin. If the problem
persists, report it on github or discord.

<h2 name="images">Images</h2>
Find images on the wiki

https://github.com/Hex27/TerraformGenerator/wiki/Biomes

https://github.com/Hex27/TerraformGenerator/wiki/Structures

<h2 name="known-bugs">Known bugs</h2>
Not maintained here. You can check the issue tracker. If you've found a bug, you can open an issue, or report it on
discord

<!-- MARKDOWN LINKS -->

[contributors-shield]: https://img.shields.io/github/contributors/Hex27/terraformgenerator.svg?style=for-the-badge

[contributors-url]: https://github.com/Hex27/terraformgenerator/graphs/contributors

[forks-shield]: https://img.shields.io/github/forks/Hex27/terraformgenerator.svg?style=for-the-badge

[forks-url]: https://github.com/Hex27/terraformgenerator/network/members

[stars-shield]: https://img.shields.io/github/stars/Hex27/terraformgenerator.svg?style=for-the-badge

[stars-url]: https://github.com/Hex27/terraformgenerator/stargazers

[issues-shield]: https://img.shields.io/github/issues/Hex27/terraformgenerator.svg?style=for-the-badge

[issues-url]: https://github.com/Hex27/terraformgenerator/issues

[spigot-tfg]: https://www.spigotmc.org/resources/75132/
