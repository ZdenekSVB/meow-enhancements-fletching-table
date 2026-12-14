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
| JEI Trades (K3) | 1.13.0-preview.8 | mistrovský bonus šípaře v datech (`master_specialty`), JEI Trades ho ukáže u úrovně Mistr |
| LambDynamicLights (K6) | 1.13.0-preview.8 | ohnivý dřík 8, Žhavá stopa 12, žárová letka 10, v ruce i za letu (`DynamicLightsPlugin`) |
| Sodium, Iris, Lithium (K5) | 1.13.0-preview.8 | `RenderCompatClientTest`: `-Pshaders` (Sodium, Iris + Complementary), `-PwithMods` (celá instance bez shaderů) |
| Mouse Tweaks, Item Scroller, Shulker Box Tooltip (K7, K8) | 1.13.0-preview.7 | ověřeno klientským testem s `-PwithMods`, napojení na SBT od preview.6 |
| JEI Trades ve hře (K3) | 1.13.0-preview.9 | snímek `jei-trades-clasp`: úroveň V, 24 smaragdů → prastará spona, i se všemi mody |
| OmniCrossbow (K10) | 1.13.0-preview.9 | kuše bez Omni střílí naši munici (`PayloadSpawnMixin`), s Omni rozhoduje OmniCrossbow; test `-Psolo` |
| Real Arrow Tip, Multi Tools (K10) | 1.13.0-preview.9 | bez úprav: náš nasazený šíp kreslíme my, slizový luk náš šíp nebere; testy v `-PwithMods` |

## K10 luky a kuše z jiných modů

Pro 26.4 skoro žádný mod s luky nevyšel (Modrinth 13. 12. 2026). Vyzkoušené v 1.13.0-preview.9: Real Arrow Tip, OmniCrossbow, Multi Tools (+ TokorotenSlime), viz tabulka výše. Real Arrow Tip, Multi Tools a JEI Trades jsou ve společné složce `../.meow-tools/testmods-26.4`, OmniCrossbow v `testmods-26.4-solo`, protože s celou sadou nenačte svá data (jeho chyba). Další luky a kuše pro 26.4 přidat, až vyjdou.

## Zvoleno A, čeká na verzi pro 26.4 (KOMPAT 14. 12. 2026)

Stav na Modrinthu 14. 12. 2026: REI nejvýš 26.3, EMI a Trinkets 1.21.1, Accessories 1.21.8.

| Mod | Co by se udělalo |
|---|---|
| EMI | nejdřív ověřit, jestli samo načte JEI plugin (JEMI); vlastní plugin jen tam, kde něco chybí |
| REI | totéž: nejdřív ověřit čtení JEI pluginu |
| Accessories (Trinkets) | toulec na zádech ve slotu; podle společného rozpisu slotů série (toulec záda, pouzdro Alchemy opasek, artefakt Archaeology krk) |
