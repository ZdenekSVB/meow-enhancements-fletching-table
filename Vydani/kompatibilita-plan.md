# Plán kompatibility s dalšími mody

Stav k 13. 12. 2026, Minecraft 26.4 Fabric. Pravidla pro celou sérii jsou ve Standardu (bod 3.7). Každý cizí mod je volitelný (`suggests`, API jen `compileOnly`).

## Hotovo

| Mod | Verze | Co dělá |
|---|---|---|
| JEI | 1.13.0-preview.4 | součástky, munice, vzory dříků, vylepšení, rozebrání na brusu, info stránky, okraje záložek |
| Jade, WTHIT | 1.13.0-preview.5 | stůl: počet vzorů a vložené plánky; mob: počet zabodnutých šípů |
| Cloth Config + Mod Menu | 1.12 | obrazovka nastavení (Cloth Config přibalený) |
| Tagy `c:` | 1.13.0-preview.5 | recepty berou `c:feathers`, `c:strings`, `c:leathers` |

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
