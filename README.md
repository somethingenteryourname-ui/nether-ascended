# Nether Ascended

A Fabric mod for Minecraft 1.21.11 that rebuilds the Nether.

- **Twice as tall.** Huge open caverns over a lava ocean, giant floating islands, stone columns, natural bridges and lava falls.
- **You can see far.** The fog is pushed way back. Every biome has its own colour, striped cliffs, glowing cracks and lights hanging from the roof.
- **Five mega islands**, each about 260 blocks across, with a colossal build and loot:
  - **The Ashen King**: a burning horned king with both hands on a giant sword. There is a treasure room under the plaza.
  - **Soulfire Cathedral**: a gothic cathedral lit by blue soul fire that you can walk through.
  - **The Heartwood**: a crimson and warped tree the size of a mountain, with a path that winds up to houses in the branches.
  - **The Worldforge**: an armoured hand comes out of the roof and hammers a glowing sword on a giant anvil.
  - **The Bone Wyrm**: a serpent skeleton wound round a golden temple. You walk in through its mouth.
- **Fortresses** get arched bridges, towers, spires and roofs. Rooms, blaze spawners, nether wart and chests stay where they were.
- **Bastions** get a ring of towers and arches with a golden piglin head over the gate.

One mega island is always close to the middle of the Nether. Type `/netherascended` to list the nearest one of every kind.

## Install

1. Install Fabric Loader for 1.21.11 and put Fabric API in your `mods` folder.
2. Get the jar from the **Actions** tab: open the newest green run and download **Nether-Ascended-jar**. Unzip it and put the jar in `mods`.
3. Turn the render distance up to 16 or more if your PC can take it.

## Worlds you already play in

Places in the Nether that nobody has visited yet are new by themselves. To make the parts you already explored new too:

1. Type `/netherascended rebuild confirm`. The owner of a single player world can do this with cheats off. On a server you need to be an operator.
2. Save and quit, then open the world again. The first loading takes longer.

- **Your builds stay:** everything within about 8 blocks of a block you placed comes back exactly as it was, with chests, item frames and named animals. Tunnels and holes that you only dug are gone.
- A portal that stands alone is removed. The game makes a new one when you walk through the other side.
- A full copy of the old Nether is saved in the world folder first, in `nether-ascended`. `/netherascended undo` brings it back.
- `/netherascended rebuild everything confirm` keeps nothing.
- `/netherascended cancel` stops a rebuild that has not happened yet.

Make your own backup of the world too, before you try it.
