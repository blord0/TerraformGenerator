![Screenshot](https://imgur.com/R84KoN2.png)

[![Contributors][contributors-shield]][contributors-url]
[![Forks][forks-shield]][forks-url]
[![Stargazers][stars-shield]][stars-url]
[![Issues][issues-shield]][issues-url]



# What I (blord) changed
Hello, I wanted to change some stuff that wasn't able to be edited in the config.yml. Here is a list of everything I changed.

Biomes now blend better and are a lot less blocky-looking on maps. The picture below has `dithering: 0.08`, `biomesection-bitshifts: 7`, `temperature-frequency: 0.008` and `moisture-frequency: 0.008` as the main changes
![Better biomes](better_biomes.png)

Biomes also form proper regions now instead of a patchwork, so you get large forests, cherry groves, oceans and mountain ranges. Region size is configurable with `biome.region-size` (default `5`), and `1` goes back to the original biome layout. Mountains in deserts and badlands are now very rare, set `biome.hotbarren-mountain-rarity` to `0` if you want them back

Added a bunch of new biomes, they're all in the [table below](#new-biomes) with how common they are and the option that changes it. Most are variants of an existing biome, so set an option to `0` if you don't want that one

Coral reefs now thin out towards their edges instead of stopping abruptly

Villages are now bigger (and in my opinion a lot better). Village size (`structures.village.size`, default `300`) and density (`structures.village.density`, default `0.82`) are configurable in `config.yml`. Village layout and shape are hardcoded, so go to [PlainsPathRecursiveSpawner.java](common/src/main/java/org/terraform/structure/village/plains/PlainsPathRecursiveSpawner.java) and [PlainsVillagePopulator.java](common/src/main/java/org/terraform/structure/village/plains/PlainsVillagePopulator.java) to modify the values. Some documentation has been done, but trial and error (or claude) will help a lot for fine-tuning

Villages can now also spawn in desert, badlands, snowy taiga, snowy wasteland, jungle and dappled forest. See [VillagePopulator.java](common/src/main/java/org/terraform/structure/village/VillagePopulator.java) if you want to add/remove biomes yourself. Stone bricks and cobblestone in the buildings now swap per biome, so desert gets sandstone and badlands gets red sandstone. Handled in the new [StoneUtils.java](common/src/main/java/org/terraform/utils/StoneUtils.java). Dappled forest villages are built from poplar (or birch on versions without it), and catacombs don't spawn there anymore

Caves now link up into one big interconnected network instead of separate disconnected pockets, using a new thin winding tunnel type (`SpaghettiCave`) that threads between the existing caves, similar to vanilla. Tunable in `config.yml` under `caves.spaghetti.frequency` and `caves.spaghetti.thickness`, and `caves.structure-suppression-threshold` still shrinks caves near large structures so they don't cut into them

Ore veins are now bigger and vary in size, since the original plugin cut most of every vein off. There are fewer veins to make up for it (`ore.<ore>.max-veins`, which replaces `max-vein-count`), and your old counts get converted automatically

The same seed now generates (almost) the same world every time, see [GenerationRandom.java](common/src/main/java/org/terraform/utils/GenerationRandom.java). A few small things like leaves, plants and the odd ore can still differ depending on the order chunks generate in

Trees and structures no longer get cut off at chunk borders when the server restarts. Blocks for chunks that haven't generated yet are saved in the world's folder, unless the server crashes. Handled in the new [PendingChanges.java](common/src/main/java/org/terraform/coregen/bukkit/PendingChanges.java)

World generation is around 10% faster

Neither sulfur, dripstone, lush, blueshroom nor crystalline caves show up with `/terra locatebiome` since they're painted onto cave interiors rather than being real biomes, so I added `/terra locatecavebiome <sulfur|dripstone|lush|blueshroom|crystalline|deep_dark>` (alias `lcb`) to point you towards a nearby candidate spot instead. Dripstone/crystalline/deep_dark are still a rough estimate, but sulfur, lush and blueshroom actually check the real biome, so those are guaranteed accurate (just a bit slower)

Custom stalactites/stalagmites built out of regular blocks (cobbled deepslate wall, cobblestone wall, sandstone wall, ice, etc) can now be turned on/off with `feature_toggle.stalactites`, without touching `cavedecorators`/`decorations` or losing walls/loot/furniture with them. Real pointed dripstone and sulfur spikes are unaffected by this

Updating a world made with an older version will leave seams where new chunks meet old ones, so a new world is best

<details>
  <summary>Bugs I fixed from the original plugin</summary>

Caves
- Lots of caves had no decorations
- Cave clusters sat on a visible grid, and some were missing
- Cave biomes changed depending on which chunk generated first
- Large lush caves only had their biome in every third chunk

Structures
- Large structures sometimes had a chunk missing
- Village leaves decayed
- Mineshaft and catacomb connecting rooms, and ancient city rooms, were the wrong size
- Schematics saved on 26.x couldn't be loaded

Terrain
- Worlds with different seeds shared cliff and ore shapes
- Badlands, Shattered Savanna, bog rivers and trees changed depending on what generated first
- Trees generating at the same time mixed up their leaves
- A remade world with a new seed could get the old one's biomes

Commands and maps
- `/terra locate` and `/terra locatebiome` could search forever
- `/terra locatebiome` only searched diagonals for rivers and beaches
- `/place structure` crashed on 1.21.9 and up
- Explorer maps showed the wrong land and water

Config
- `heightmap.land-height-amplifier` didn't work properly, it now multiplies the height above sea level
- `structures.technical.megachunk.max-structures-per-megachunk` did nothing
- `structures.catacombs.max-levels` wasn't always respected
- Badlands mines copied the mineshaft spawn ratio, they now have `structures.badlands-mine.spawnratio`

</details>

<h3 name="new-biomes">New biomes</h3>

| New Biome | Contested Biome | Chance to replace % | Option |
| ------- | ------- | -------- | -------- |
| Blueshroom Islands | Mushroom Islands | 20% | `biome.blueshroomisland.chance` |
| Blueshroom Caves | Lush Caves (and large lush caves) | 4% | `biome.cave.blueshroom-cluster.lush-replace-chance` |
| Cherry Mountains | Cold mountains (Birch Mountains) | 33% | `biome.cherrymountains.weight` |
| Cherry Arched Cliffs | Transition flat land (Plains, Meadow, Elevated Plains, Gorge, Petrified Cliffs, Arched Cliffs) | 2.8% | `biome.cherryarchedcliffs.weight` |
| Flower Forest Arched Cliffs | Transition flat land (Plains, Meadow, Elevated Plains, Gorge, Petrified Cliffs, Arched Cliffs) | 2.8% | `biome.flowerarchedcliffs.weight` |
| Red Rock Arched Cliffs | Hot barren flat land (Desert, Badlands) | 12.5% | `biome.redrockarchedcliffs.weight` |
| Lush Arched Cliffs | Humid flat land (Forest, Flower Forest, Jungle, Sparse Jungle, Bamboo Forest, Dark Forest, Swamp, Mangrove) | 4.7% | `biome.lusharchedcliffs.weight` |
| Snowy Arched Cliffs | Snowy flat land (Snowy Taiga, Snowy Wasteland, Ice Spikes) | 7.7% | `biome.snowyarchedcliffs.weight` |
| Scarlet Arched Cliffs | Cold flat land (Eroded Plains, Scarlet Forest, Cherry Grove, Taiga, Dappled Forest) | 4.5% | `biome.scarletarchedcliffs.weight` |
| Blueshroom Arched Cliffs | Arched Cliffs | 6% | `biome.blueshroomarchedcliffs.chance` |
| Dripstone Arched Cliffs | Arched Cliffs | 5.6% | `biome.dripstonearchedcliffs.chance` |
| Frozen Arched Cliffs | Snowy Arched Cliffs | 15% | `biome.frozenarchedcliffs.chance` |
| Frozen Scarlet Arched Cliffs | Scarlet Arched Cliffs | 15% | `biome.frozenscarletarchedcliffs.chance` |
| Snowy Cherry Grove | Cherry Grove | 8% | `biome.snowycherrygrove.chance` |
| Glow Reef | Coral Reef Ocean | 10% | `biome.glowreef.chance` |
| Amethyst Caves | Crystalline Caves | 6% | `biome.cave.amethyst-cluster.crystalline-replace-chance` |
| Sculk-infested Dripstone | Dripstone Caves | 5% | `biome.cave.sculk-dripstone-cluster.dripstone-replace-chance` |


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
