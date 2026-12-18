# Uralte Zauber balance explorer

From the project root, run `tools/balance/build.sh` with the project's Gradle prerequisites, Python 3 and Node 18 or later. The script runs the headless `magic.masterHoldRequirements` test, generates a self-contained page, checks its model and copies it to `docs/magic-system/balance-explorer.html`. Open the file directly in a browser.

The Gradle init script puts the exporter on the development server classpath only. It uses the normal game test server setup and a fresh configuration. The resulting `build/balance/snapshot.json` contains the loaded spell channels, default growth curve and fused wands. Changes to spells, behavior, config defaults or wand parts require a fresh export. The exporter lists skipped spells in the server log if they still use wand mana.

For page-only changes, run `python3 tools/balance/build.py && node tools/balance/test.js` and open `build/balance/index.html`.

## Reading the numbers

- **Compare days** chooses the highest conductivity reachable by successive fusions. This is an upper bound with every material available. Each fusion starts rested, at full reserve. The solver uses neutral crystals and checks the previous wand, Lys outflux, stamina and mana.
- **Bind** requires enough wand conductivity at step 0. **Cast** also checks the mage's outflux and reserve at that step. Every held spell starts for one tick of its regular drain. The optional `minimum_flux` value scales with the dial and sets a floor for both outflux and conductivity without changing mana or stamina costs. The strongest step can therefore be a brief burst.
- Repeated casts and upkeep estimates stop before health loss or insufficient mana. They exclude regeneration, gear bonuses, target-dependent pricing, hunger casting and the cost of sustaining other spells. Misfire probability is displayed separately.
- The comparison assumes all books are available. Changing practice days preserves the selected wand and affinities. The starter wand in the fusion route lets you test a fresh mage.
