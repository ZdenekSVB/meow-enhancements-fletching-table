# Fletching Table – funkce a chování

Dokument podle bodu 3.8 Standardu série popisuje celkový stav modu (Minecraft 26.4, verze 1.13.0-preview.9) a mění se ve stejném commitu jako kód.

## Funkce bez dalších modů

### Šípařský stůl a jeho stránky

- **Otevření stolu:** pravé kliknutí na šípařský stůl otevře náš stůl místo prázdného vanilla bloku. Záložky vlevo: Munice, Součástky, Úložiště, Vylepšení, Toulec. (`FletchingTableMixin`, `FletchingMenu`, test `FletchingGameTest.opensVanillaTable`)
- **Munice:** začíná slotem na dřík; po vložení se ukáže místo na hrot a letku. Dílčí šípy se doplňují postupně, výsledek vznikne až odebráním. (`FletchingBatch.match`, test `FletchingGameTest.shaftWorkbench`)
- **Přímá výroba:** celá tyč + celá surovina na hrot + celé pírko dají 6 šípů; jedna celá surovina jinak dá 4 díly, připravený díl se platí 1 na šíp. (`FletchingBatch`, test `FletchingGameTest.materialEconomy`)
- **Součástky:** z jedné suroviny 4 hroty, 4 dříky nebo 4 letky. Nástroj z držáku se jen opotřebuje o jedno použití za odebranou dávku (běžná pravidla očarování). (`FletchingBatch.cut`, `BenchTool`, test `FletchingGameTest.workshopPlansAndToolWear`)
- **Nástroje stolu:** krumpáč na hroty, sekera na dříky, meč na pírka. Pazourek chce aspoň kamenný krumpáč, železo železný, diamant diamantový, netherit netheritový (tag `meow_fletching:netherite_pickaxes`). (`BenchTool`, test `ModCompatTest.toolTagsStillTakeVanillaTools`)
- **Sdílený stůl:** vstupy, vzory a toulec patří konkrétnímu stolu, hráči u něj mají společné vstupy. Rozbitý stůl vysype vzory, materiál, toulec i vložené plánky. (`BlueprintShelf`, `TableRemovalMixin`, test `FletchingGameTest.sharedBlueprintShelf`)
- **Popisek výsledku:** před odebráním ukáže stejné vlastnosti jako hotový šíp. (`ArrowTooltip`, klientský test `FletchingClientTest.runTest`)

### Plánky stolu

- **Plánek stolu – Úložiště / Vylepšení / Toulec:** vloží se na zamčenou záložku („Vlož plánek“), stránku odemkne natrvalo a zůstane ve stole až do jeho rozbití. (`FletchingMenu.upgradeFor`, `BlueprintShelf`, test `FletchingGameTest.tablePlanRecipes`)
- **Úložiště:** věšák na 6 vzorů, 3 sdílené nástroje a 6 materiálů na vylepšení (pryskyřice, střep ozvěny, sliz, prismarinový střep, křemen, ametyst). Bez Úložiště se věci po zavření vrátí hráči. (`BlueprintShelf`, test `FletchingGameTest.sharedBlueprintShelf`)
- **Starší stoly:** stůl, který už měl uložené vzory nebo materiál, dostane Úložiště sám; dřív naučené vzory se při otevření vrátí hráči jako předměty. (`BlueprintShelf.grantLegacyStorage`, test `FletchingGameTest.legacyTablesKeepTheirStorage`)

### Vzory

- **Slot na vzor vpravo nahoře (Munice, Součástky):** bez Úložiště v něm leží vzor, který právě používáš; s Úložištěm levé tlačítko / kolečko přepne na další uložený, pravé na předchozí. Součástky berou jen vzory hrotů. (`FletchingMenu`, test `FletchingGameTest.patternSlot`)
- **Vzor hrotu – Průraz / Tržná rána:** odemknou průrazný a ozubený tvar pro všechny 4 materiály hrotu; Základní tvar umí každý stůl. (`HeadShape.available`, test `FletchingGameTest.specializedArrows`)
- **Vzory dříku – Žhavá stopa, Zásah trhlinou, Boční vítr, Redstonový impulz:** přepnou Munici na ladění dříku; 3 lapisy (u Redstonového impulzu 3 redstony) + 2 úrovně za dávku až 4 kusů. (`ShaftUpgrade`, test `FletchingGameTest.elementalShafts`)
- **Vzor dříku – Redstonový impulz se vyrábí na ponku:** papír mezi 2 redstonovými pochodněmi, hotový šíp mezi 2 měděnými ingoty, 3 redstonové bloky. (recept `redstone_pulse_pattern`, test `CopperArrowTest.pulseBlueprintRecipe`)

### Hroty, dříky a letky

- **Hroty:** Pazourkový, Železný, Diamantový a Netheritový hrot, každý ve třech tvarech. Železo +15 %, diamant +30 %, netherit +50 % základního poškození proti pazourku. (`HeadMaterial`, test `FletchingGameTest.specializedArrows`)
- **Ozubený hrot:** až dvojnásobné poškození bez zbroje, s pohlcenou zbrojí slábne. **Průrazný hrot:** 55 % základního poškození, zbroj uplatní jen 35 % redukce; vykrytý štítem má 50% šanci na půl srdce. (`ArrowheadArmorMixin`, `PiercingArrows`, testy `ArrowheadBalanceTest.dispenserAgainstZombies`, `ArrowheadBalanceTest.blockedPiercingArrows`)
- **Dříky:** tyčka, kost, bambus, ohnivá tyč, endová tyč, tyč větrníka a hromosvod (Dřík z hromosvodu); sekera z jedné suroviny udělá 4. (`ArrowParts.Body`, test `FletchingGameTest.shaftWorkbench`)
- **Bez hrotu / bez opeření:** šíp bez hrotu má poloviční poškození, bez opeření 75 % rychlosti a dvojnásobný rozptyl. (`ArrowParts.UNFLETCHED_SPEED`, test `FletchingGameTest.flightAndImpact`)
- **Letka a Větrná letka:** meč rozřeže pírko na 4 Letky. 4 větrné náboje kolem Letky = Větrná letka; 8 nábojů kolem pírka = Větrné pírko. Rychlost +25 %. (`FlightVane`, test `ArrowUpgradeTest.windFeatherRecipeAndFlight`)
- **Proudová letka:** prismarinový střep + Letka; ve vodě šíp zpomaluje jako ve vzduchu. (`FlightVane.TIDE`, test `ArrowUpgradeTest.impactModifiersAndWaterDrag`)
- **Žárové, Magmové, Chorusové, Fantomové pírko:** 8 prášků z ohnivé tyče / magmových krémů / pukavých chorusů / blan fantoma kolem pírka = 1 pírko; Shulkerové: schránka shulkera mezi 8 pírky = 8 pírek. Meč z pírka udělá 4 letky. (recepty `*_feather`, test `ArrowUpgradeTest.dimensionalFeathersRecipesAndParts`)
- **Účinky zvláštních letek:** Žárová v Netheru a Chorusová v Endu +25 % rychlosti, Magmová +25 % u hořícího šípu, Fantomová o 40 % menší pád, Shulkerová se stáčí k nepřátelům do 6 bloků. Zrychlení nepřidává poškození. (`FlightVane`, `ArrowFlightMixin`, test `ArrowUpgradeTest.dimensionalVanesInFlight`)
- **Výměna letky:** zvláštní letka jde nasadit i na hotový šíp a nahradí jinou zvláštní letku; šíp nese nejvýš jednu. (`FlightVane.apply`, test `ArrowUpgradeTest.dimensionalFeathersRecipesAndParts`)

### Šípy a jejich vlastnosti

- **Šíp z ohnivé tyče:** zapálí cíl a vhodné místo dopadu. Se Žhavou stopou má každý blok letu 20% šanci pustit oharek, který dopadne až o 4 bloky níž. (`BlazeEmbers`, test `FletchingGameTest.embersFallFromFlight`)
- **Šíp z endové tyče:** letí bez gravitace a zasáhne endermana; pod 0,20 bloku za tick spadne jako jeden předmět. Zásah trhlinou zasáhne viditelný cíl shora až na 32 bloků. (`ArrowFlightMixin`, `EndermanArrowMixin`, testy `FletchingGameTest.slowEndArrowBecomesOneItem`, `FletchingGameTest.riftStrikeAndRecovery`)
- **Šíp z větrné tyče:** při zásahu vyvolá poryv. Boční vítr za letu odhazuje tvory do stran v dosahu 2 bloků a má poloviční gravitaci. (`BreezeArrows`, testy `BreezeArrowTest.burstOnBlocksAndMobs`, `BreezeArrowTest.crosswindHalvesDrop`)
- **Šíp z hromosvodu:** zásah entity pod širým nebem může přivolat blesk: jasno/suchý biom 5 %, sníh 15 %, déšť 35 %, bouřka 50 %. Redstonový impulz dá zasaženému bloku signál 15 na 1 sekundu. (`CopperArrows`, `RedstonePulse`, testy `CopperArrowTest.lightningAtImpact`, `CopperArrowTest.redstonePulseOnImpact`)
- **Přežití šípu:** dřík rozhoduje při dopadu: dřevo 20 %, ohnivá a větrná tyč 35 %, bambus 40 %, kost 50 %, měď 70 %, endová tyč 80 %. Rozbitý šíp zanechá úlomky v barvě dříku. (`ArrowParts.survivesImpact`, testy `ArrowUpgradeTest.survivalOnBlockImpact`, `RecoveryTest.survivalAndDeathDropsForEachShaft`)
- **Vzhled:** hrot, dřík a letka jsou vidět v inventáři, v luku, kuši i za letu a vydrží znovunačtení světa. Přibalené balíčky vzhledu „Meow • B – Odkorněný“ a „Meow • C – S kůrou“. (`ArrowAppearanceMixin`, `ArrowVisuals`, test `FletchingGameTest.projectileAppearanceSurvivesReload`)
- **Popisek šípu:** šance na rozbití a zachování, materiály a účinky; volitelně jen se Shiftem. (`ArrowTooltip`, klientský test `FletchingClientTest.runTest`)
- **Kreativní záložky:** „Meow – Lučištnické vybavení“ a „Meow – Šípy“. (`MeowFletching`, klientský test `FletchingClientTest.runTest`)

### Vylepšení šípů (vložky)

- **Stránka Vylepšení:** vlevo celý šíp, vedle materiál; 1 materiál vystačí až na 4 stejné šípy, cena se odečte při převzetí. S Úložištěm se materiál vybírá přímo na lístku. (`ArrowInlays.apply`, testy `ArrowUpgradeTest.storedInlayMaterial`, `ArrowUpgradeTest.tableKeepsIndependentSlots`)
- **Materiály:** Pryskyřice = jisté zachování šípu (jen jednou); Sliz = zpomalení a slizovatění 5 s za úroveň; Prismarin +10/25 % vodním tvorům a menší odpor ve vodě; Křemen +10/25 % tvorům Netheru; Ametyst +10/15 % všem. (`ArrowInlays`, test `ArrowUpgradeTest.impactModifiersAndWaterDrag`)
- **Střep ozvěny:** jednou otevře druhé místo (druhá úroveň nebo jiný materiál). (`ArrowInlays.expanded`, test `ArrowUpgradeTest.impactModifiersAndWaterDrag`)

### Toulce

- **Velikosti:** Kožený toulec 64, Měděný 128, Zlatý 192, Smaragdový 256, Toulec ozvěn 512 šípů. (`QuiverItem`, test `FletchingGameTest.tierPocketCapacities`)
- **Výroba na ponku:** Kožený ze 4 kůží, 2 provázků a prázdného vaku (`SewQuiverRecipe`). Vyšší stupeň přenese šípy, jméno, barvy a režim; Měděný ze 2 kožených, Toulec ozvěn potřebuje Prastarou sponu toulce. (`QuiverUpgradeRecipe`, testy `FletchingGameTest.leatherQuiverRecipe`, `FletchingGameTest.upgradeLoadedQuivers`)
- **Přihrádky:** na stránce Toulec 1, 2 nebo 4 stejné přihrádky, od 256 šípů i 8. Menší počet se povolí, jen když se obsah vejde bez míchání. Starý 3×16 a 4×8 se převede. (`Quiver.layouts`, testy `FletchingGameTest.quiverWorkbench`, `FletchingGameTest.quiverLayoutsAndLegacyItems`)
- **Toulec v ruce:** pravé kliknutí ho otevře; plnění a vybírání klikem v inventáři, pravé kliknutí toulcem na prázdný slot vyndá až stack z vybrané přihrádky. (`QuiverItem`, `QuiverMenu`, testy `FletchingGameTest.portableQuiver`, `RecoveryTest.quiverInventoryClicks`, `RecoveryTest.withdrawSelectedQuiverPocket`)
- **Výběr přihrádky:** Ručně (Alt + kolečko, klávesa V „Přepnout přihrádku toulce v inventáři“), Postupně, Nejplnější; nastavuje se na stránce Toulec a pamatuje si ho toulec. (`PocketOrder`, `Quiver.selection`, test `FletchingGameTest.quiverPriorities`)
- **Priorita toulců:** toulec v ruce má přednost, pak podle nastavení Nejdřív rychlá lišta / Nejdřív hlavní inventář / Toulec s nejvíce šípy. Nabitá kuše si šíp ponechá. (`QuiverPriority`, `QuiverAmmo`, test `FletchingGameTest.quiverSuppliesWeapons`)
- **Barvení:** na ponku barvivo nad toulcem obarví horní část, pod ním spodní, vlevo popruh, vpravo pásky; stejné barvivo sytí, jiné přimíchá. (`QuiverDyeRecipe`, `QuiverPaint`, test `FletchingGameTest.directionalQuiverDyes`)
- **Praní:** pravé kliknutí na kotel s vodou nebo vhození dovnitř smyje všechny barvy za 1 hladinu; obsah zůstane. (`QuiverCauldronMixin`, test `FletchingGameTest.washQuiverInWaterCauldron`)
- **Náhled toulce:** v inventáři přihrádky s počty a zvýrazněnou vybranou přihrádkou, automatický režim s popiskem. (`Quiver.Preview`, `QuiverPreview`, klientský test `FletchingClientTest.runTest`)

### Kuše a odměny za achievementy

- **Munice do kuše:** při nabíjení podrž v druhé ruce nástroj, barvivo, zlatou pampelišku, zkušební klíč, pochodeň, redstonovou pochodeň, sazenici nebo osivo; nabije se 1 kus i s Multishotem, po dopadu se dá sebrat. (`CrossbowPayload`, test `PayloadTest.crossbowLoadsHeldItem`)
- **Nástroje:** zásah použije nástroj nebo vytěží blok jako ruční těžba (Fortune, Silk Touch, opotřebení, Adventure seznam). Další nástroje přidá tag `meow_fletching:crossbow_tools`. (`CrossbowPayload`, testy `PayloadTest.workAtImpact`, `PayloadTest.crossbowPickUsesPlayerMiningLoot`, `PayloadTest.adventurePickRespectsCanBreak`, `PayloadTest.taggedToolsAndOres`)
- **Barviva:** přebarví vlnu, koberec, betonový prášek, terakotu, sklo, svíčky, postel (obě poloviny), shulkerovou schránku, vlajky, kus kožené zbroje podle výšky zásahu a polštář. (`DyeBlocks`, testy `PayloadTest.dyeShotsOnConcrete`, `PayloadTest.dyedEquipmentByImpact`)
- **Odemčení:** nástroje odemkne pokrok Two Birds, One Arrow, barviva Who's the Pillager Now?. Bez pokroku krátká nápověda nad lištou, po získání kartička „Nová munice do kuše!“. (`CrossbowUnlock`, `CrossbowUnlockToast`, test `PayloadTest.crossbowAdvancementUnlocks`)

### Ponk a brus

- **Plánky na ponku:** Úložiště (3 provázky, 2 papíry, sud, 3 dřevěné půlbloky), Vylepšení (3 železné ingoty, 2 ametysty, kovářský stůl), Toulec (provázky, kůže, stojan na zbroj). (recepty `*_plan`, test `FletchingGameTest.tablePlanRecipes`)
- **Rozebrání šípu:** Shift + pravé kliknutí šípem na brus rozloží 1 šíp na skutečné díly; vypadnou před brus, sebrat jdou po 1 s. Vylepšení a jméno zůstanou na dříku. (`ArrowGrindstone`, testy `RecoveryTest.grindstoneArrowActions`, `RecoveryTest.brokenArrowSalvage`)
- **Odebrání vzoru dříku v brusu:** odčaruje celý stack a vrátí asi osminu zaplacených XP; Shift + klik zpracuje jen to, co se vejde do inventáře. (`ShaftUpgrade.grindstoneRefund`, `GrindstoneMenuMixin`, testy `RecoveryTest.grindstonePatternRefund`, `RecoveryTest.grindstoneBatchQuickMove`)

### Mobové a šípy

- **Kostlivci:** střílí dřík kost 60 %, dřevo 25 %, bambus 10 %, měď 5 %; 20% šance na Ametyst I. (`MobArrows.choose`, `MobAmmoMixin`, test `ArrowUpgradeTest.mobAmmunition`)
- **Pillageři a illusioner (tag `meow_fletching:raider_archers`):** dřevo 70 %, kost 20 %, bambus 10 %; hrot základní 50 %, průrazný 25 %, ozubený 25 %; 20% šance na Ametyst I. (`MobArrows`, testy `ArrowUpgradeTest.mobAmmunition`, `ModCompatTest.illagerArchersShootTheRaiderMix`)
- **Kořist střelců:** šípy z moba odpovídají nabité kuši nebo poslednímu výstřelu včetně dílů a vylepšení; počet dál určuje tabulka kořisti a Looting. (`MobArrows.matchArrowDrops`, `MobArrowLootMixin`, testy `MobArrowLootTest.deathDropsMatchActualShotsAndVanillaLooting`, `MobArrowLootTest.fallbackAndSavedAmmunition`, `ArrowUpgradeTest.realMobShotsCarryUpgrades`)
- **Zabodnuté šípy:** šíp, který přežije zásah, zůstane viditelně v mobovi a po smrti vypadne se jménem a vylepšeními. Rozbitý vrátí hrot (pazourek 20 %, železo 60 %, diamant 90 %, netherit 100 %) a letku (20 %, Větrná 50 %, nastavitelné). Infinity a nesbíratelné střely nic nevrací. (`EmbeddedArrows`, test `RecoveryTest.arrowsOnMobDeath`)
- **Přesnost zásahu:** tolerance kolize kolem hitboxu nejvýš 1/16 bloku. (`ArrowHitMarginMixin`, test `RecoveryTest.arrowGrazingDistance`)

### Šípař a loot ve vanilla stavbách

- **Nabídky šípaře:** 1: pavučiny, dřevěné šípy s pryskyřicí; 2: pírka, luk; 3: dvě ze tří (pryskyřice, sliz, ametyst); 4: jedna z pěti (Kožený 2–4, Měděný 4–10, Zlatý toulec 12–20 smaragdů, prismarin, křemen); 5: kompletní průrazné a ozubené šípy. (data `villager_trade/fletcher`, test `ArrowUpgradeTest.fletcherRolledOffers`)
- **Mistrovský bonus:** každý mistr navíc stále nabízí jedno podle UUID: Vzor hrotu – Tržná rána nebo Průraz za 12, nebo Prastarou sponu toulce za 24 smaragdů. Bonusy jsou v datech (`villager_trade/fletcher/master_*.json` v tagu `minecraft:fletcher/level_5`) s podmínkou `meow_fletching:master_specialty`: běžné losování mistra je přeskočí, takže mistr má dál dva šípy a jeden bonus; datapack může cenu změnit nebo přidat další bonus. (`MasterFletcherTrade`, `MasterSpecialtyCondition`, `MasterFletcherMixin`, testy `FletchingGameTest.masterFletcherPatternAndClasp`, `ArrowUpgradeTest.fletcherRolledOffers`)
- **Truhly:** základna nájezdníků 35 % Průraz, netherová pevnost 30 % Žhavá stopa, endové město 30 % Zásah trhlinou, vstup do zkušební komnaty 30 % Boční vítr. (`MeowFletching.onInitialize` – `LootTableEvents.MODIFY`, test `FletchingGameTest.findPatterns`)

### Nastavení

- **Obrazovka nastavení (Cloth Config, přibalený):** otevře se z Mod Menu nebo tlačítkem „Šípařský stůl…“ v Možnostech; ukládá se do `config/meow-fletching.json`, starý `meow-fletching.properties` se převede. (`FletchingConfig`, `FletchingConfigScreen`, `QuiverSettings`, klientský test `FletchingClientTest.runTest`)
- **Můj klient:** Který toulec použít jako první, Vlastnosti šípů jen se Shiftem, Částice letek. (`FletchingConfig.Client`, bez testu)
- **Hratelnost (platí server, posílá se klientům):** Zrychlení letek 25 % (0–100), Menší pád fantomové letky 40 % (0–90), Dosah shulkerové letky 6 bloků (2–16), Síla stáčení 12 % (1–50), Šance vrátit letku z moba 20 % a Větrnou 50 % (0–100). (`FletchingConfig.Gameplay`, test `ArrowUpgradeTest.gameplaySettingsTravelToClients`)
- **Letky:** každou z pěti nových letek jde vypnout; vyrábí se dál, ale šíp letí jako obyčejný a popisek ukáže „vypnuto v nastavení“. (`FletchingConfig.Gameplay.enabled`, test `ArrowUpgradeTest.gameplaySettingsTravelToClients`)
- **Příkazy:** mod žádné nemá.

## S dalšími mody

Každý cizí mod je volitelný (`suggests` ve `fabric.mod.json`, API jen `compileOnly`). Bez něj se nic nemění.

| Mod (id) | Co se změní | Napojení | Kód | Test | Od verze |
|---|---|---|---|---|---|
| JEI (`jei`) | recepty Součástky, Munice, Vzory dříků, Vylepšení, Rozebrání na brusu; info u stolu, plánků, toulců a vzorů; záložky a lístek stolu nepřekrývá panel JEI | entrypoint `jei_mod_plugin` | `client/jei/FletchingJeiPlugin`, `BenchCategory`, `BenchRecipes`, `FletchingScreen.extraAreas` | `BenchRecipesTest.recipeViewsMatchTheTable` | 1.13.0-preview.4 |
| Jade (`jade`) | u stolu „Vzory: X z 6“ a vložené plánky, u moba „Zabodnuté šípy: N“ | entrypoint `jade` | `client/compat/JadePlugin`, `BenchTooltip`, `BlueprintShelf.LOOKS` | `TableLookTest.summaryFollowsTheTable` (stůl), šípy bez testu | 1.13.0-preview.5 |
| WTHIT (`wthit`) | totéž jako Jade | `waila_plugins.json` | `client/compat/WthitPlugin`, `BenchTooltip` | `TableLookTest.summaryFollowsTheTable` (stůl), šípy bez testu | 1.13.0-preview.5 |
| Mod Menu (`modmenu`) + Cloth Config (`cloth-config`, přibalený) | nastavení ze seznamu modů; bez Mod Menu tlačítko v Možnostech | entrypoint `modmenu`, závislost `cloth-config` | `client/FletchingModMenu`, `FletchingConfigScreen` | `ArrowUpgradeTest.gameplaySettingsTravelToClients` | 1.13.0-preview.2 |
| Shulker Box Tooltip (`shulkerboxtooltip`) | toulec ukáže přihrádky v jejich náhledu, vybraná zvýrazněná | entrypoint `shulkerboxtooltip` | `compat/ShulkerBoxTooltipPlugin` | bez testu | 1.13.0-preview.6 |
| Controlify (`controlify`) | kurzor ovladače skáče i na dřevěná tlačítka a lístek stolu; klávesu V převezme sám | entrypoint `controlify` | `client/compat/ControlifyPlugin`, `FletchingScreen.snapPoints` | bez testu | 1.13.0-preview.6 |
| Farmer's Delight (`farmersdelight`) | nůž zastane meč při řezání pírek | tag `meow_fletching:blades` ⊃ `#c:tools/knife` (nepovinně) | `BenchTool.BLADE` | `ModCompatTest.toolTagsStillTakeVanillaTools` (jen vanilla strana) | 1.13.0-preview.6 |
| Advanced Netherite (`advancednetherite`) | jejich 4 netheritové krumpáče tvarují netheritové hroty | tag `meow_fletching:netherite_pickaxes` | `BenchTool.canShape` | `ModCompatTest.toolTagsStillTakeVanillaTools` (jen vanilla strana) | 1.13.0-preview.6 |
| Friends and Foes (`friendsandfoes`) | jejich illusioner střílí směs pillagera (platí i pro vanilla illusionera) | tag `meow_fletching:raider_archers` | `MobArrows`, `MobAmmoMixin` | `ModCompatTest.illagerArchersShootTheRaiderMix` | 1.13.0-preview.6 |
| Dungeons and Taverns (`mr_dungeons_andtaverns`, data `nova_structures`) | vzory v truhlách: tábory nájezdníků Průraz, netherové pevnosti Žhavá stopa, hrady v Endu Zásah trhlinou, svatyně a pevnosti Boční vítr, 30 %; také jejich přestavěné truhly v sídle illagerů (`minecraft:chests/illager_mansion/pillager_chest`, Průraz) a v netherové pevnosti (`minecraft:chests/nether_fortress/fort_inside`, Žhavá stopa), které vanilla nemá | data: loot table id v `LootTableEvents.MODIFY` | `StructureLoot` | `ModCompatTest.structureChestsGetThemedPatterns` | 1.13.0-preview.6 |
| Moog's End Structures (`mes`) | lodě a vzácné truhly v Endu: Zásah trhlinou, 30 % | totéž | `StructureLoot` | `ModCompatTest.structureChestsGetThemedPatterns` | 1.13.0-preview.6 |
| Moog's Voyager Structures (`mvs`) | pillager Průraz, warped věž Žhavá stopa, ostrovy a věže Boční vítr, 30 % | totéž | `StructureLoot` | `ModCompatTest.structureChestsGetThemedPatterns` | 1.13.0-preview.6 |
| Moog's Soaring Structures (`mss`) | hrady a arény na nebi Boční vítr, 30 % | totéž | `StructureLoot` | `ModCompatTest.structureChestsGetThemedPatterns` | 1.13.0-preview.6 |
| Formations (`formationsoverworld`, `formationsnether`) | čarodějnická věž Průraz, kamenná věž Boční vítr, blackstone hrad a dům v Netheru Žhavá stopa, 30 % (zatím nefunkční, viz níže) | totéž | `StructureLoot` | `ModCompatTest.structureChestsGetThemedPatterns` | 1.13.0-preview.6 |
| Towers of the Wild (`totw_modded`) | truhly věží Boční vítr, 30 % | totéž | `StructureLoot` | `ModCompatTest.structureChestsGetThemedPatterns` | 1.13.0-preview.6 |
| Mody s peřím, provázkem a kůží (tagy `c:`) | recepty pírek, toulců a plánků berou `#c:feathers`, `#c:strings`, `#c:leathers` | data: recepty | `data/meow_fletching/recipe/*.json` | `FletchingGameTest.leatherQuiverRecipe`, `ArrowUpgradeTest.dimensionalFeathersRecipesAndParts` (vanilla předměty) | 1.13.0-preview.5 |
| JEI Trades (`jeitrades`) | ukáže i mistrovský bonus šípaře (vzory hrotu, sponu) u úrovně Mistr, protože čte obchody z dat | data: bonusy v tagu `minecraft:fletcher/level_5` | `MasterFletcherTrade.specialties`, `MasterSpecialtyCondition` | `FletchingGameTest.masterFletcherPatternAndClasp` (data, která JEI Trades čte), `RenderCompatClientTest` (snímek `jei-trades-clasp` s `-PwithMods`) | 1.13.0-preview.8 |
| LambDynamicLights (`lambdynlights`) | svítí šíp s ohnivým dříkem (8), se Žhavou stopou (12) a se žárovou letkou (10) v ruce, na zemi i za letu; ve vodě ne | entrypoint `lambdynlights:initializer` | `client/compat/DynamicLightsPlugin`, `ArrowGlow`, `ArrowAppearance.meow$glow` | `RenderCompatClientTest` (`-Pshaders`, `-PwithMods`) | 1.13.0-preview.8 |
| Sodium, Iris, Lithium | zabodnuté šípy, náklad kuše a nasazený šíp v luku se kreslí stejně, i se shadery Complementary | nic, jen test | – | `RenderCompatClientTest` (`-Pshaders`: Sodium, Iris + Complementary; `-PwithMods`: celá testovací instance bez shaderů) | 1.13.0-preview.8 |
| OmniCrossbow (`omnicrossbow`) | kuše bez jejich očarování Omni střílí naši munici (nástroje, barviva, pochodně…) jako dřív; s Omni rozhoduje OmniCrossbow, co nabitý předmět udělá | priorita mixinu na `ProjectileWeaponItem.shoot` | `PayloadSpawnMixin`, `CrossbowPayload.omniEnchanted` | `ModCompatTest.omniCrossbowKeepsOurPayload` (`runGameTest -Psolo`) | 1.13.0-preview.9 |
| Real Arrow Tip (`real-arrow-tip`) | nasazený šíp z Fletchingu v luku i kuši kreslí Fletching, vanilla šípy s lektvarem Real Arrow Tip | nic | `NockedItemRendererMixin` | `RenderCompatClientTest` (`-PwithMods`) | 1.13.0-preview.9 |
| Multi Tools (`ts_multitools`) | jejich slizový luk střílí vlastní šípy zdarma, naše šípy ani toulec nebere | nic | – | `ModCompatTest.multiToolsSlimeBowLeavesOurArrows` | 1.13.0-preview.9 |
| Mody s nástroji do kuše | další nástroje jdou nabít do kuše | tag `meow_fletching:crossbow_tools` | `CrossbowPayload.isTool` | `PayloadTest.taggedToolsAndOres` | 1.6.1 |

Klientský test se všemi 5 Meow mody a mody z instance meow-kompatibilita: `./gradlew runClientGameTest -PwithMods` (od 1.13.0-preview.6).
Test vykreslování se shadery: `./gradlew runClientGameTest -Pshaders` (Sodium, Iris s Complementary z `../.meow-tools/shaderpacks`, LambDynamicLights; od 1.13.0-preview.8).
Serverový test s mody, které se všemi ostatními nenačtou (`../.meow-tools/testmods-26.4-solo`, teď OmniCrossbow): `./gradlew runGameTest -Psolo` (od 1.13.0-preview.9).

**Známé problémy a co se úmyslně nemění**

- Formations Nether a Overworld pro 26.4 jsou sestavené pro starší Minecraft a padají; vzory pro jejich truhly v `StructureLoot` čekají.
- Ecologics 2.8.0 padá vedle Farmer's Delight; není to náš problém.
- S JEI byl lístek s vložkami na stránce Vylepšení překrytý seznamem JEI; opraveno hlášením oblasti (`FletchingScreen.extraAreas`) od 1.13.0-preview.7.
- Se Shulker Box Tooltip ukazuje toulec přihrádky v náhledu SBT, vybraná je zvýrazněná; bez něj zůstává náš náhled.
- Item Scroller (přes malilib) bere kolečko myši hned na začátku `MouseHandler.onScroll`. Alt + kolečko nad toulcem proto zpracuje Fletching dřív (`QuiverScrollFirstMixin`), jinak by Item Scroller zároveň vytáhl šíp z přihrádky. Opraveno od 1.13.0-preview.7, hlídá `FletchingClientTest.runTest` s `-PwithMods`.
- Shader Complementary padá ve stínovém průchodu Sodia, když běží celá testovací instance („Missing uniform SkySampler“, viděno v Mob Variants); se samotným Sodium a Iris funguje. Shadery se proto testují v `-Pshaders`, ne v `-PwithMods`.
- OmniCrossbow 1.1.6 kontroluje svá data (`OmniUtil.holderValidatorForContext`), zatímco hra ještě souběžně načítá ostatní registry. S mnoha mody to nestihne a svět se nenačte („unbound value omnicrossbow:intangible“). Je to chyba OmniCrossbow, proto leží v `testmods-26.4-solo` a testuje se zvlášť s `-Psolo`.
- `runGameTest -PwithMods` (serverové testy se všemi mody) nejde: Xaero lib padá při startu testovacího serveru („Registry is not frozen yet“). Se všemi mody se proto testuje jen klient.
- Mouse Tweaks a Item Scroller (K7) a Shulker Box Tooltip (K8) hlídá celý klientský test s `-PwithMods` (přetahování, kolečko, náhled toulce); vlastní napojení na ně není potřeba.
- Peří z jiných modů (`c:feathers`) platí jen v receptech na ponku; šípařský stůl bere jako celé pírko jen vanilla pírko (`FletchingBatch.wholeFeather`).

## S ostatními Meow mody

- **Archaeology:** Prastará spona toulce se dá vykopat v podezřelém štěrku u stezkových ruin (váha 6 v běžné, 15 ve vzácné tabulce, asi 0,6 % / 1,5 %) a JEI ji ukáže mezi nálezy naleziště. Napojení je jen na straně Archaeology (`FletchingCompat`, `SiteFinds`, testy `ArchaeologyGameTest.fletchingClaspJoinsTrailFindsOnlyWhenInjected`, `JeiClientTest`); Fletching kód na Archaeology neodkazuje.
- **Alchemy:** kód na Fletching neodkazuje (jen GUI je postavené podle stolu). Kotel s lektvarem máčí jen `minecraft:arrow` (16 na hladinu); šípy z Fletchingu s jiným dříkem či hrotem se v něm nemáčí. Šípy s lektvarem jdou do toulce (tag `minecraft:arrows`) a do receptu Vzor dříku – Redstonový impulz (`meow_fletching:complete_arrows`).
- **Mob Variants:** žádný odkaz v kódu na obou stranách. Fletching volí munici podle typu moba (`minecraft:skeleton`, tag `raider_archers`), takže varianty těchto mobů střílí stejnou směs; schopnost `quick_draw` střílí přes vanilla `performRangedAttack`. Netestováno.
- **Animal Genetics:** žádné napojení v kódu.

## Možná později

Plán: [`../Vydani/kompatibilita-plan.md`](../Vydani/kompatibilita-plan.md)

Rozhodnuto (KOMPAT „vše co má smysl“, 13. 12. 2026): K3, K5, K6, K7, K8 hotové v 1.13.0-preview.8, K10 v 1.13.0-preview.9.
- K1 EMI, K2 REI, K9 Accessories: zvoleno A (KOMPAT 14. 12. 2026), udělá se, až vyjdou pro 26.4. Stav na Modrinthu 14. 12. 2026: REI nejvýš 26.3, EMI a Trinkets 1.21.1, Accessories 1.21.8.

Možná později (pro 26.4 zatím nevyšlo):
- EMI: nejdřív ověřit, jestli sám načte JEI plugin; vlastní plugin jen kde něco chybí.
- REI: totéž, nejdřív ověřit čtení JEI pluginu.
- Accessories (Trinkets): toulec na zádech ve slotu podle společného rozpisu slotů série.
