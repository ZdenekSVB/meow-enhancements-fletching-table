# Plán kompatibility s dalšími mody

Stav k 13. 12. 2026, Minecraft 26.4 Fabric. Pravidla pro celou sérii jsou ve Standardu (bod 3.7). Každý cizí mod je volitelný (`suggests`, API jen `compileOnly`).

## Hotovo

| Mod | Verze | Co dělá |
|---|---|---|
| JEI | 1.13.0-preview.4 | součástky, munice, vzory dříků, vylepšení, rozebrání na brusu, info stránky, okraje záložek |
| Jade, WTHIT | 1.13.0-preview.5 | stůl: počet vzorů a vložené plánky; mob: počet zabodnutých šípů |
| Cloth Config + Mod Menu | 1.12 | obrazovka nastavení (Cloth Config přibalený) |
| Tagy `c:` | 1.13.0-preview.5 | recepty berou `c:feathers`, `c:strings`, `c:leathers` |
| Shulker Box Tooltip | 1.13.0-preview.6 | náhled přihrádek toulce (POP P1) |
| Farmer's Delight | 1.13.0-preview.6 | nůž (`c:tools/knife`) místo meče na stole (POP P2) |
| Stavby: Dungeons and Taverns, Moog's, Formations, Towers of the Wild | 1.13.0-preview.6 | vzory v truhlách podle tématu, `StructureLoot` (POP P4) |
| Advanced Netherite | 1.13.0-preview.6 | jejich krumpáče v `meow_fletching:netherite_pickaxes` (POP P6) |
| Friends and Foes | 1.13.0-preview.6 | illusioner v `meow_fletching:raider_archers` (POP P7) |
| Controlify | 1.13.0-preview.6 | body přichycení kurzoru u tlačítek stolu (POP P8) |
| Testovací instance | 1.13.0-preview.6 | `./gradlew runClientGameTest -PwithMods`: klientský test se všemi 5 Meow mody a mody z instance meow-kompatibilita (POP P9–P13) |
| JEI a Item Scroller | 1.13.0-preview.7 | JEI nepřekrývá lístek s vložkami (`extraAreas`), Alt + kolečko nad toulcem jde přednostně toulci (`QuiverScrollFirstMixin`); celý klientský test s `-PwithMods` prošel |

## Čeká na výběr (kód KOMPAT, artifact „Kompatibilita s dalšími mody“)

- K3 JEI Trades / Just Enough Professions: mistrovská odměna šípaře.
- K5 Sodium, Iris, Lithium: test vykreslování (projde se ručně v testovací instanci, SERIE S3/S7).
- K6 LambDynamicLights: svítící ohnivé šípy.
- K7 Mouse Tweaks, Item Scroller a K8 Shulker Box Tooltip: test.
- K10 luky a kuše z jiných modů.

## Možná později (pro 26.4 zatím nevyšlo)

| Mod | Co by se udělalo |
|---|---|
| EMI | nejdřív ověřit, jestli samo načte JEI plugin (JEMI); vlastní plugin jen tam, kde něco chybí |
| REI | totéž: nejdřív ověřit čtení JEI pluginu |
| Accessories (Trinkets) | toulec na zádech ve slotu; podle společného rozpisu slotů série (toulec záda, pouzdro Alchemy opasek, artefakt Archaeology krk) |
