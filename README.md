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

## What this project adds / 本项目新增内容

- **will support C&B**

- **Static entity rendering:** saved entities, all three display-entity types, nested passengers, item frames and their
  items or maps, paintings, player heads and skins are included in rendered tiles. Display transformations, persistent
  item components, custom models and version-dependent NBT formats are handled where available.<br>
  **静态实体渲染：** 将存档中的实体、全部三种展示实体、嵌套乘客、物品展示框及其中的物品或地图、画、玩家头颅及其皮肤渲染到地图瓦片中；并尽可能兼容展示变换、持久化物品组件、自定义模型以及不同版本的 NBT 格式。
- **World decorations:** sign text, hanging signs, banner colours and pattern layers (including namespaced data-pack
  patterns), map data and custom painting variants are rendered as part of the exported world.<br>
  **世界装饰渲染：** 导出世界时同时渲染告示牌文字、悬挂告示牌、旗帜颜色与图案层（包括带命名空间的数据包图案）、地图数据和自定义画变体。
- **One-shot offline export:** the CLI can render a save without a Minecraft server and publish a self-contained static
  website suitable for a normal web server, GitHub Pages or Cloudflare Pages. Map views, dimensions and static markers
  remain available; live players and automatic world updates are intentionally omitted.<br>
  **一次性离线导出：** CLI 无需 Minecraft 服务器即可渲染存档，并生成可独立部署到普通 Web 服务器、GitHub Pages 或 Cloudflare Pages 的静态网站。地图视图、维度切换和静态标记仍然可用，但不包含在线玩家和世界自动更新功能。
- **Lossless compact output:** Brotli-compressed map data, a lazy browser WASM fallback, indexed PRBM geometry,
  content-hashed dynamic textures and referenced-texture filtering reduce the deployed site size and bandwidth use.
  `export-report.json` records file counts, raw/gzip/Brotli sizes, the largest file and hosting-limit warnings.<br>
  **无损紧凑输出：** 通过 Brotli 地图数据压缩、浏览器端按需加载的 WASM 回退解码器、索引化 PRBM 几何、基于内容哈希的动态纹理以及仅保留实际引用纹理，减少部署体积和带宽消耗。`export-report.json` 会记录文件数量、原始/gzip/Brotli 体积、最大文件及托管平台限制警告。
- **Export controls and performance:** `--threads` enables bounded parallel rendering and report generation, while
  `--no-cave-culling` includes enclosed interiors and other low-skylight spaces that BlueMap normally removes.<br>
  **导出控制与性能：** `--threads` 用于启用有界并行渲染和报告生成；`--no-cave-culling` 则可保留 BlueMap 通常会剔除的封闭室内及其他低天空光区域。

Entity and decoration output represents the state stored in the save. It does not reproduce animations, interactions, live player state or other server-side behaviour.

实体和装饰的输出仅代表存档中保存的静态状态，不会还原动画、交互、在线玩家状态或其他服务器端行为。

## Using BlueMap
You can download BlueMap from [here](https://github.com/BlueMap-Minecraft/BlueMap/releases).  
Read the [installation instructions](https://bluemap.bluecolored.de/wiki/getting-started/Installation.html) to get started!

### One-shot static export / 一次性静态导出

The standalone CLI can render a save directly into a server-independent static website:

独立 CLI 可以直接将存档渲染为不依赖 Minecraft 服务器的静态网站：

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

该命令会自动发现存档中的维度。导出结果可部署到任意静态文件托管服务；在线玩家和世界自动更新功能会被主动禁用。使用 `export --help` 可查看维度筛选、资源包配置、Cloudflare Pages 输出限制检查、洞穴剔除控制、渲染并发以及安全替换现有输出目录等选项。

#### Export targets / 导出目标

`--target` accepts three values (the default is `generic`):

`--target` 支持以下三个值（默认为 `generic`）：

| Value / 参数值 | Behaviour / 行为 |
| --- | --- |
| `generic` | Produces a platform-neutral static site without platform-specific limit warnings. Suitable for a local HTTP server, object storage, or another static host. / 生成不含平台限制警告的通用静态站点，适用于本地 HTTP 服务、对象存储或其他静态托管平台。 |
| `github-pages` | Produces the same static site and warns in `export-report.json` if its size exceeds the GitHub Pages 1 GiB published-site limit. / 生成相同的静态站点，并在站点超过 GitHub Pages 的 1 GiB 发布限制时写入报告警告。 |
| `cloudflare-pages` | Adds a `_headers` file with long-lived immutable caching for `/maps/*`, and reports the Cloudflare Pages file-count and per-file limits. / 额外生成 `_headers` 缓存规则，并检查 Cloudflare Pages 的文件数量及单文件大小限制。 |

Every target uses relative resource URLs and creates `.nojekyll`, so a `generic` export can also be hosted on GitHub Pages. The exact GitHub target name is `github-pages`, not `github-page`.

所有目标都使用相对资源 URL 并生成 `.nojekyll`，因此 `generic` 输出同样可以部署到 GitHub Pages。GitHub 目标的准确名称是 `github-pages`，不是 `github-page`。

#### Export options / 导出参数

The required options are `--world`, `--output`, and `--minecraft-version`. Optional controls are `--config`, `--dimensions`, `--target`, `--threads`, `--no-cave-culling`, `--force`, and `--help`. Run the following command for the authoritative syntax:

必填参数为 `--world`、`--output` 和 `--minecraft-version`。可选参数包括 `--config`、`--dimensions`、`--target`、`--threads`、`--no-cave-culling`、`--force` 和 `--help`。可通过以下命令查看准确语法：

```shell
java -jar bluemap-cli.jar export --help
```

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
