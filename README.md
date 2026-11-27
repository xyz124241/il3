# RelicAltar 3.0 (ItemLock + Scythe + Altar, connected to ACI)

Replaces v2. Build on GitHub (Actions) or `mvn clean package`. Delete the old `config.yml` and `altar-recipes.yml`
in `plugins/RelicAltar/` once, so the new defaults are created.

## Commands
| Command | Who | What |
|---|---|---|
| `/relics` | everyone | Shows every relic that can be forged, its recipe, remaining crafts and whether you carry the ingredients |
| `/relic` | OP | Admin menu: item lock, altar recipes, get Altar / Scythe |
| `/relic give <altar\|scythe\|aci:id\|mc:MATERIAL> [player] [amount]` | OP | give item |
| `/relic reset <item>` / `list` / `removealtar` / `reload` | OP | counters, altar list, remove, reload |
| `/lock` | OP | lock / unlock items |

## Altar
* 3D model (idle / active), mineable by everyone (natural and crafted altars), drops the altar item.
* GUI = real crafting layout: only the 3x3 grid + result.
* Ingredients: only ACI items + potions (potion type is checked). Configurable.
* Normal relic: spins a few seconds, then drops. **Mythic** relic (toggle in the recipe editor): spins 5 min,
  coordinates are broadcast at start and at drop.
* ACI items / relics can no longer be crafted (or seen) in normal crafting tables.

## Scythe
Netherite-sword base, 500 durability, shield break, mace smash + shockwave. Anvil accepts all sword, axe and mace
enchantment books (Density, Breach, Wind Burst work).
