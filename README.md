[![title-banner](https://bluecolored.de/paste/BluemapBanner.png)](https://bluemap.bluecolored.de/)

<div align="center">

create **3D**-maps of your Minecraft worlds and display them in your browser  
**>> [DEMO MAP](https://bluecolored.de/bluemap) <<**


[![GitHub issues](https://img.shields.io/github/issues-raw/BlueMap-Minecraft/BlueMap)](https://github.com/orgs/BlueMap-Minecraft/projects/2)
[![GitHub all releases](https://img.shields.io/github/downloads/BlueMap-Minecraft/BlueMap/total)](https://github.com/BlueMap-Minecraft/BlueMap/releases)
[![GitHub release (latest by date)](https://img.shields.io/github/v/release/BlueMap-Minecraft/BlueMap)](https://github.com/BlueMap-Minecraft/BlueMap/releases/latest)
[![Discord](https://img.shields.io/discord/665868367416131594?label=discord)](https://discord.gg/zmkyJa3)

</div>

<br>
<br>

## What is BlueMap
BlueMap is a program that reads your Minecraft world files and generates not only a map, but also 3D-models of the whole surface.
With the web-app you then can look at those in your browser and basically view the world as if you were ingame! 
Or just look at it from far away to get an overview.

[![screenshot](https://bluecolored.de/paste/BlueMapScreenshot.jpg?2)](https://bluecolored.de/bluemap)

BlueMap comes as a Spigot/Paper or Sponge Plugin, as a Fabric or Forge-Mod and you can also use BlueMap without any Server
from the Command-Line as a standalone tool.

If installed as a Plugin/Mod, BlueMap **renders asynchronously** to your MinecraftServer-Thread. 
This means at no time it will block your server-thread directly. 
So as long as your CPU is not fully utilized, your server should not be slowed down while BlueMap is rendering.

## What ReBlueMap adds

ReBlueMap is an extended BlueMap build focused on producing a more complete, portable snapshot of a world. In addition
to the upstream BlueMap features, this project adds:

- **Static entity rendering:** saved entities, all three display-entity types, nested passengers, item frames and their
  items or maps, paintings, player heads and skins are included in rendered tiles. Display transformations, persistent
  item components, custom models and version-dependent NBT formats are handled where available.
- **World decorations:** sign text, hanging signs, banner colours and pattern layers (including namespaced data-pack
  patterns), map data and custom painting variants are rendered as part of the exported world.
- **One-shot offline export:** the CLI can render a save without a Minecraft server and publish a self-contained static
  website suitable for a normal web server, GitHub Pages or Cloudflare Pages. Map views, dimensions and static markers
  remain available; live players and automatic world updates are intentionally omitted.
- **Lossless compact output:** Brotli-compressed map data, a lazy browser WASM fallback, indexed PRBM geometry,
  content-hashed dynamic textures and referenced-texture filtering reduce the deployed site size and bandwidth use.
  `export-report.json` records file counts, raw/gzip/Brotli sizes, the largest file and hosting-limit warnings.
- **Export controls and performance:** `--threads` enables bounded parallel rendering and report generation, while
  `--no-cave-culling` includes enclosed interiors and other low-skylight spaces that BlueMap normally removes.

Entity and decoration output represents the state stored in the save. It does not reproduce animations, interactions,
live player state or other server-side behaviour. ReBlueMap is an independent extension and is not an official upstream
BlueMap release.


## Using BlueMap
You can download BlueMap from [here](https://github.com/BlueMap-Minecraft/BlueMap/releases).  
Read the [installation instructions](https://bluemap.bluecolored.de/wiki/getting-started/Installation.html) to get started!

### One-shot static export

The standalone CLI can render a save directly into a server-independent static website:

```shell
java --enable-native-access=ALL-UNNAMED -Xmx8G -jar bluemap-cli.jar export \
  --world ./world \
  --output ./site \
  --minecraft-version 1.21.6 \
  --target github-pages \
  --threads 6 \
  --no-cave-culling
```

The command discovers dimensions automatically. The result can be served by any static file host; live players and
automatic world updates are intentionally disabled. Use `export --help` for dimension filters, resource-pack config,
Cloudflare Pages output checks, cave-culling control, render concurrency, and safe replacement of an existing output
directory.

Here you can see how many servers are using BlueMap:

[![BlueMap Graph](https://metrics.bluecolored.de/bluemap/graph.php?1)](https://metrics.bluecolored.de/)

## Development
### Clone
If you have git installed, simply use the command `git clone --recursive https://github.com/BlueMap-Minecraft/BlueMap.git` to clone BlueMap.

### Build
In order to build BlueMap you simply need to run the `./gradlew release` command in BlueMap's root directory.
You can find the compiled JAR files in `./build/release`.

### Issues
You found a bug, have another issue?  
First, make sure it's not on your end, if you are unsure you can always ask about it in our [Discord](https://bluecolo.red/map-discord).  
If you are sure it's a bug on BlueMap's end, please create an issue [here](https://github.com/BlueMap-Minecraft/BlueMap/issues)!

### Contributing
You are welcome to contribute!
Just create a pull request with your changes :)

**If you want to have your changes merged, make sure they are complete, documented and well tested!**

Keep in mind that we have to maintain all new features and keep supporting them in the future.
This means we always can decide to not accept a PR for any reason.

## Links
**TODO-List:** https://github.com/orgs/BlueMap-Minecraft/projects/2  
**Wiki:** https://bluecolo.red/map-wiki  
**Discord:** https://bluecolo.red/map-discord  
**Reddit:** https://www.reddit.com/r/BlueMap  

---

[![JetBrainsLogo](https://bluemap.bluecolored.de/assets/jetbrains.svg)](https://www.jetbrains.com/?from=BlueMap)<br>
<br>
Special thanks to [JetBrains](https://www.jetbrains.com/?from=BlueMap) for giving out an OpenSource-Licence for BlueMap development!
