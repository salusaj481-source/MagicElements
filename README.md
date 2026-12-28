# Magic Elements — Minecraft 1.21.11 / Fabric

A client + server Fabric mod with ten selectable elements, persistent per-player mana and levels, a selection screen, keybinds, a custom HUD panel, and spell effects.

## Elements

- Fire — destructive blast, flame particles, may ignite nearby air blocks.
- Water — destructive blast and extinguishes nearby fire.
- Ice — destructive blast and freezes water at the impact area.
- Lightning — destructive blast with electric sparks.
- Earth — destructive blast with stone/dust particles.
- Air — destructive blast with cloud trails.
- Lava — destructive blast with lava particles and embers.
- Darkness — destructive blast with sculk-soul particles.
- Light — destructive blast with end-rod particles.
- Nature — destructive blast with green growth particles.

Every element has five levels. Levels increase the spell radius, range, particle count and reduce cooldown. Mana regenerates over time. Progress is stored on the player's persistent command tags.

## Controls

- `M` — open the element selection screen.
- `R` — cycle to the next element.
- `V` — cast the selected spell.
- `G` — upgrade the selected element.

The in-game HUD shows the mod controls. The vanilla action bar displays the selected element, level, mana and magic points.

## Commands

- `/magic` or `/magic menu` — show the element list.
- `/magic select fire` — select an element (`fire`, `water`, `ice`, `lightning`, `earth`, `air`, `lava`, `dark`, `light`, `nature`).
- `/magic next` — cycle elements.
- `/magic cast` — cast a spell.
- `/magic upgrade` — spend magic points to upgrade the selected element.
- `/magic status` — show mana and progress.

## Build

Requires Java 21. Run `gradle build`. The remapped mod JAR is written to `build/libs/MagicElements-1.1.0.jar`.

The included GitHub Actions workflow builds the JAR on every push and on manual workflow dispatch. Download it from the workflow run's **Artifacts** section.

## Notes

- The spell system intentionally leaves unbreakable blocks, block entities (for example chests and machines), bedrock, barriers and end portal frames untouched.
- Destructive spells can affect terrain. Test in a backup world first.
- This project is source code; the JAR must be compiled by Gradle/GitHub Actions before installation.
