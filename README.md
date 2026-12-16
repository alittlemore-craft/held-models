# A Little More: Held Models

Choose which items appear in 3D in your hands. Items keep their usual appearance in the inventory.

![A compass shown as an inventory icon, a 3D model, and in both hands.](docs/media/held-compass.png)

## Features

- **Model settings.** Enable held models by category or by item.
- **Tools and equipment.** Hold tools, swords, bows, crossbows, arrows, tridents,
  maces and totems in 3D. Tipped arrows show their potion color. Loaded
  crossbows show their arrows or fireworks.
- **Dials and accessories.** Clocks, compasses, goat horns and leads have volume
  in hand. Clock faces and compass needles keep moving.
- **Visible bucket contents.** See the liquid or supported creature you carry.
- **Endurance 0.2.0.** In **Tools**, each hook's setting controls its fitted
  grip, thrown head and chain together. Turn it off to see them in 2D.
  Loose heads and handles have separate settings. Choose folded gliders under
  **Instruments and other items**. Open canopies always appear in 3D.
- **Evasion.** The smoke arrow, bomb, Slipstep Phial,
  Throwing Knife, Smoke Cartridge and Smoke Signal Rocket have optional hand
  models. Find each item by name under **Items** in the settings.

## Play

**Minecraft 1.21.1 · NeoForge 21.1.248 · Java 21.** Install on the client with
Modefite 1.0.1+1.21.1 and Puzzle 2.3.0. Starting with 0.1.0.alpha.6, disable Refined Tools
if you used it with a previous version. Open **Mods → Held Models → Configure**
from the title screen to set all items in a category or override one item.
Select **Use category** to clear an individual override. Select **Done** to save.
In Aeroscapes Reimagine, the pack’s **3D held-item models** switch controls the
feature for all items.

[Player guide](https://alittlemore-craft.github.io/docs/en/mods/held-models/) · [Руководство](https://alittlemore-craft.github.io/docs/ru/mods/held-models/) · [Models and integration](https://alittlemore-craft.github.io/docs/en/mods/held-models/integrations/)

[Changelog](CHANGELOG.md)

## Publishing

For the Modrinth version, set the environment to client only and use
[`dependencies.json`](publishing/modrinth/dependencies.json) as the
version's required dependencies. Use exact version IDs so the launcher
can install both loader mods. Verify from a clean
client profile after publishing.

## Credits

Refined Tools by patovskiz inspired the visual style. The original models and renderers come from
Aeroscapes Reimagine. Released under
[GPL-3.0-or-later](LICENSE). See [the notices](src/main/resources/META-INF/NOTICE.txt).
