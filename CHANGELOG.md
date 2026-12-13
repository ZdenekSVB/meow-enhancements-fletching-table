# Meow Enhancements – Fletching Table

Nové číslo verze dostává větší herní změna nebo ucelená sada funkcí. Drobné úpravy textů a vzhledu sbíráme do příštího vydání.

## 1.13.0-preview.9 · luky a kuše z jiných modů

- **OmniCrossbow:** kuše bez jejich očarování Omni dál střílí naši munici (nástroje, barviva, pochodně a další) tak jako dřív. Dosud ji OmniCrossbow přebíjel svými střelami. S Omni rozhoduje OmniCrossbow.
- **Real Arrow Tip, Multi Tools:** vyzkoušené, fungují bez úprav. Náš šíp v luku kreslíme my, slizový luk z Multi Tools naše šípy ani toulec nebere.
- **JEI Trades:** ověřené ve hře, mistrovský bonus šípaře (prastará spona, vzory hrotu) je vidět u úrovně V.

## 1.13.0-preview.8 · svítící šípy, obchody v datech, shadery

- **LambDynamicLights:** šípy s ohnivým dříkem svítí v ruce i za letu jako ohnivá tyč, se Žhavou stopou jasněji. Svítí i šíp se žárovou letkou. Ve vodě světlo zhasne.
- **Mistrovský bonus šípaře v datech:** vzory hrotu a prastará spona jsou teď obyčejné obchody v datech, takže je ukáže JEI Trades a datapack jim může změnit cenu. Každý mistr dál nabízí dva šípy a jeden bonus podle svého UUID, stávající vesničané se nemění.
- **Sodium, Iris a shadery:** zabodnuté šípy, náklad kuše a nasazený šíp v luku jsme vyzkoušeli se Sodiem a se shaderem Complementary v Iris.
- **Mouse Tweaks, Item Scroller, Shulker Box Tooltip:** ověřené testem se všemi mody z testovací instance.

## 1.13.0-preview.7 · oprava s JEI a Item Scrollerem

- **JEI:** seznam předmětů JEI už nepřekrývá lístek s vložkami na stránce Vylepšení a nebere mu kolečko myši.
- **Item Scroller (a další mody, které berou kolečko v inventáři):** Alt + kolečko nad toulcem přepne přihrádku a nic jiného. Dřív Item Scroller zároveň vytáhl šíp z přihrádky.
- **Dokumentace:** nový soubor `Dokumentace/funkce.md` popisuje všechny funkce, jak se chovají s jinými mody a s ostatními Meow mody.
- **Test se všemi mody:** klientský test běží i s 52 oblíbenými mody z testovací instance (`-PwithMods`).

## 1.13.0-preview.6 · oblíbené mody

- **Shulker Box Tooltip:** toulec ukazuje své přihrádky v jeho náhledu a vybraná přihrádka je zvýrazněná. Bez tohoto modu zůstává náš náhled.
- **Stavby z jiných modů:** vzory šípů leží i v truhlách Dungeons and Taverns, Moog's End, Voyager a Soaring Structures, Formations a Towers of the Wild. Tábory a pevnosti nájezdníků mají Průraz, netherové pevnosti Žhavou stopu, lodě a hrady v Endu Zásah trhlinou, věže a ostrovy na nebi Boční vítr. Šance je stejná jako u vanilla staveb (30 %).
- **Farmer's Delight:** nůž zastane na stole meč při úpravě peří. Platí pro každý nůž ve skupině `c:tools/knife`.
- **Advanced Netherite:** jejich netheritové krumpáče tvarují netheritové hroty jako netheritový krumpáč.
- **Friends and Foes:** jejich illusioner střílí stejnou směs šípů jako pillager. Platí i pro vanilla illusionera.
- **Controlify:** na ovladači kurzor ve stole skáče i na dřevěná tlačítka a na lístek s vložkami. Klávesy modu (přepínání přihrádek toulce) Controlify převezme sám.

## 1.13.0-preview.5 · Jade a WTHIT

- S modem Jade nebo WTHIT uvidíš při pohledu na šípařský stůl, kolik vzorů v něm je a které plánky má vložené (Úložiště, Vylepšení, Toulec). Bez těchto modů se nic nemění.
- Při pohledu na moba Jade a WTHIT ukážou, kolik šípů v něm je zabodnutých.
- Recepty modu berou peří, provázek a kůži i z jiných modů, pokud je zařadí do společných skupin (`c:feathers`, `c:strings`, `c:leathers`).
- Plán kompatibility s dalšími mody je v `Vydani/kompatibilita-plan.md`, včetně modů, které pro Minecraft 26.4 zatím nevyšly.

## 1.13.0-preview.4 · JEI

- S modem JEI (Just Enough Items) ukáže práci šípařského stolu jako recepty. Bez JEI se nic nemění a JEI se nemusí instalovat.
  - **Součástky:** hroty, dříky a letky ze surovin i s nástrojem a vzorem, který k tomu stůl potřebuje.
  - **Munice:** šípy z dílů po krocích, ze surovin rovnou 6 šípů a zvláštní letky na hotový šíp.
  - **Vzory dříků:** Žhavá stopa, Zásah trhlinou, Boční vítr a Redstonový impulz, s přísadou a cenou v úrovních.
  - **Vylepšení:** všechny materiály na hotové šípy.
  - **Rozebrání na brusu:** co ze šípu vypadne.
- Informace v JEI pro šípařský stůl, plánky stolu, toulce (barvení) a vzory (kde je najdeš).
- Toulce z ponku JEI ukazuje sám. Záložky stolu nepřekrývá postranní panel JEI.
- Každý recept, který JEI ukazuje, projde v testech skutečným stolem a musí dát stejný výsledek.

## 1.13.0-preview.3 · Minecraft 26.4

- Mod běží na Minecraftu 26.4 (Fabric API 0.169.3). Verze pro 26.3 končí u 1.13.0-preview.2.
- Hraje se stejně jako v 1.13.0-preview.2, změnilo se jen napojení na novou verzi hry: šípy z dávkovače, kreslení slotů ve stole a v toulci, Alt + kolečko nad toulcem a obrazovka nastavení.

## 1.13.0-preview.2 · nastavení

- Nastavení přes Cloth Config. S modem Mod Menu se otevře ze seznamu modů, bez něj tlačítkem Šípařský stůl… v Možnostech. Cloth Config je přibalený v modu, nic dalšího se neinstaluje.
- **Můj klient:** pořadí toulců, vlastnosti šípů jen se Shiftem a částice letek.
- **Hratelnost:** zrychlení letek, menší pád fantomové letky, dosah a síla stáčení shulkerové letky a šance vrátit letku z moba. Platí ve vlastním světě a v LAN, na cizím serveru platí hodnoty serveru, které se klientům posílají.
- **Letky:** každou novou letku jde vypnout. Šíp s vypnutou letkou letí jako obyčejný a popisek to ukáže.
- Nastavení je v `config/meow-fletching.json`. Dřívější volba pořadí toulců se do něj převede.

## 1.13.0-preview.1 · letky pro Nether a End

- Pět nových pírek: 8 ingrediencí kolem obyčejného pírka dá jedno celé pírko. Z něj rovnou vyrobíš 6 šípů, nebo ho mečem v Součástkách rozřežeš na 4 letky. Letka se nasazuje i na hotový šíp a nahradí jinou zvláštní letku.
  - **Žárové pírko** z prášku z ohnivé tyče: v Netheru šíp vyletí o 25 % rychleji a doletí dál.
  - **Magmové pírko** z magmového krému: hořící šíp (Plamen nebo průlet ohněm či lávou) jednou zrychlí o 25 %.
  - **Chorusové pírko** z pukavého chorusového ovoce: v Endu šíp vyletí o 25 % rychleji a doletí dál.
  - **Fantomové pírko** z blány fantoma: šíp padá o 40 % méně a letí plošší drahou.
  - **Shulkerové pírko** ze schránky shulkera uprostřed a 8 pírek kolem (dá 8 pírek): šíp se za letu mírně stáčí k nepřátelským mobům do 6 bloků před sebou.
- Zrychlení z letek nepřidává poškození, stejně jako u větrné letky.
- Nové letky mají vlastní tvar textury podle materiálu a jsou v kreativní záložce i v ukázkách stolu.

## 1.12.1-preview.1 · ukázky nářadí

- Prázdné sloty na krumpáč, meč a sekeru střídají ukázky všech použitelných nástrojů jako ostatní sloty: krumpáč od kamenného po netheritový, meč a sekeru od dřevěného po netheritový. S vloženou surovinou na hrot se střídají jen krumpáče, které ji opracují.

## 1.12.0 · šípařská dílna a plánky

Plné vydání shrnuje všechny změny od 1.10.1, tedy náhledové verze 1.11.0-preview.1 až 1.12.0-preview.2 níže. Navíc oproti 1.12.0-preview.2:

- Ve slotu na vzor teď levé tlačítko přepne na další uložený vzor a pravé na předchozí. Dřív byly směry prohozené.
- Mod má ikonu série Meow Enhancements.

## 1.12.0-preview.2 · plánky a dřevěný stůl

- Rozšíření stolu už neodemykají sousední bloky. Vyrábí se tři plánky: Úložiště (provázek, papír, sud, dřevěné půlbloky), Vylepšení (železo, ametyst, kovářský stůl) a Toulec (provázek, kůže, stojan na zbroj). Plánek se vkládá na zamčené záložce a zůstane ve stole. Při rozbití stolu vypadne.
- Bez Úložiště se věci po zavření vrátí hráči, s ním zůstanou ve stole. Starší stoly, které už měly uložené vzory nebo materiál, dostanou Úložiště automaticky.
- Vpravo nahoře na Munici a Součástkách je místo pro vzor. Bez Úložiště do něj patří vzor, který právě používáš. S Úložištěm se v něm kliknutím nebo kolečkem přepínají uložené vzory. Součástky berou jen vzory hrotů.
- Vzor dříku přepne Munici na ladění: dřík a 3 lapisy (u měděného dříku redstone) za 2 úrovně.
- Nové GUI stolu: tmavý dřevěný rám, světlá deska a záložky s ikonou a názvem. Nářadí visí na stojanu na každé pracovní stránce. Úložiště je věšák na vzory s policí na materiál. Vylepšení má svěrák a lístek vpravo mimo okno; s Úložištěm se materiál vybírá přímo na lístku. Toulec má kožené pásky s volbou přihrádek a výběru.

## 1.12.0-preview.1 · šípařská dílna

- Munice začíná místem pro dřík. Po jeho vložení se ukážou místa pro hrot a letku. Ikona hrotu v záhlaví otevírá výrobu jednotlivých součástek. Nařezání jedné celé suroviny dá čtyři díly, přímá výroba ze tří celých surovin šest šípů.
- Surový dřík opracuje sekera, celé pírko libovolný meč. Pro pazourek, železo, diamant a netherit je potřeba postupně kamenný, železný, diamantový a netheritový krumpáč nebo vyšší úroveň. Připravené díly lze skládat bez nářadí. Každý použitý nástroj se opotřebuje o jedno použití za odebranou dávku podle běžných pravidel očarování.
- Sud přímo po straně stolu otevře úložiště vzorů, tří sdílených nástrojů a šesti materiálů na vylepšování. Kovářský stůl vedle otevře vylepšování šípů, stojan na zbroj na sousedním místě úpravy toulce. Věci zůstanou v šípařském stole i po odebrání souseda. Materiál hrotu určuje potřebný nástroj.
- Na každé pracovní ploše je vlastní uspořádání. U vylepšení je lístek s účinkem materiálu a velikostí dávky, u toulce mají volba počtu kapes i způsobu výběru společný vzhled koženého pásku. Vývojové přepínače rozložení a cyklování ukázek jsou odstraněné.
- Osm větrných nábojů kolem pírka vytvoří jedno větrné pírko pro přímou výrobu šesti šípů. V Součástkách z něj mečem vyrobíš čtyři větrné letky. Recept ze čtyř nábojů a jedné připravené letky zůstává.
- Prismarinový střep a letka ve výrobní mřížce dávají proudovou letku. Šíp s ní ve vodě zpomaluje jako ve vzduchu. Prismarinové vylepšení zvlášť přidává 10 / 25 % poškození vodním tvorům. Při rozebrání se vrátí osazený typ letky.
- Jedna pryskyřice zajistí až čtyřem sbíratelným šípům 100% přežití nárazu. Druhou dávku nelze utratit za stejný účinek. Na starších šípech se dvěma pryskyřicemi se uvolní druhé místo.

## 1.11.0-preview.3 · zásahy šípů, barviva, toulce a brusný kámen

- U betonu můžeš výstřelem přebarvit sypký betonový prášek. Ztvrdlý blok, schody i půlblok si ponechají barvu a v survivalu barvivo dopadne vedle nich.
- Střela s barvivem obarví zasažený kus kožené zbroje podle výšky zásahu. Nově obarví také položený polštář a podklad stojící nebo nástěnné vlajky.
- Boční poryv při dopadu Breeze šípu i při průletu šípu s vylepšením Crosswind odhodí běžného blízkého moba na rovině přibližně o pět bloků.
- Tolerance kolize šípů kolem hitboxu je nejvýše 1/16 bloku. Zabodnuté šípy se přichytí k povrchu modelu moba a pohybují se se zasaženou částí. Toulec zobrazuje i ruční režim výběru přihrádky.
- Pravým kliknutím toulcem na prázdný slot v inventáři vyndáš až jeden stack šípů z přihrádky, ze které bys právě střílel. Toulec zůstane na kurzoru.
- Při rozebrání šípu plížením a pravým kliknutím vypadnou součástky před brusný kámen. Zvednout je lze po jedné sekundě.
- Za odebrání vylepšení dříku podle vzoru vrací brusný kámen přibližně osminu zaplacených XP. Při odčarování části dávky vyplatí jen podíl odebraných kusů. Starší šípy počítají s cenou dávky čtyř šípů na druhé úrovni.
- Při smytí barvy z toulce v kotli s vodou se ozve krátké šplouchnutí. Funguje při použití toulce v ruce i při jeho vhození do vody.

## 1.11.0-preview.2 · kořist střelců a nabídky šípaře

- Když mobovi padnou šípy, odpovídají jeho nabité kuši nebo poslednímu vystřelenému šípu včetně hrotu, dříku a vylepšení. I střelec zabitý před prvním výstřelem používá svoji dostupnou munici. Počet šípů dál určuje tabulka kořisti a Looting.
- Šípař na 3. úrovni nabízí dvě z možností pryskyřice, sliz a ametyst. Na 4. úrovni losuje jedinou nabídku z pěti stejně pravděpodobných možností. Kožený toulec stojí 2–4 smaragdy, měděný 4–10 a zlatý 12–20. Zbývající dvě nabídky jsou prismarinový střep a křemen. Materiály se prodávají po 1–2 kusech za 2–4 smaragdy. Echo shard si hráč dál shání jinde. Již vylosované obchody si vesničané ponechají.

## 1.11.0-preview.1 · pracovní deska a vylepšení šípů

- Vložené suroviny, katalyzátor, toulec a vzory zůstávají u konkrétního stolu i po zavření a načtení světa. Při rozbití stolu vypadnou. Hráči u stejného stolu mají společné vstupy.
- Pracovní místa jsou vyznačena přímo na dřevěné desce. Prozatím je vybraná varianta A1 s krátkými záložkami vlevo a kartičkou s ukázkami surovin. D2 zůstává hratelnou alternativou s klikacími předměty na desce a střídáním ukázek přímo v prázdném poli. Ze dvou ikon vpravo v záhlaví mění levá rozložení stolu a pravá nápovědu.
- Pryskyřice zvyšuje přežití celého šípu o 20 nebo 40 procentních bodů, nejvýše na 100 %. Sliz dává zpomalení i slizovatění na 5 nebo 10 sekund. Echo shard jednou otevře druhý slot pro dvě stejné nebo dvě různé přísady.

### Další změny od 1.10.1

- V brusném kameni můžeš odčarovat celý stack stejných šípů nebo dříků se schopností ze vzoru. Při Shift + kliknutí se zpracuje jen množství, které se vejde do inventáře. Zbytek zůstane očarovaný ve vstupu.

- Boční vítr při jednom průletu odhodí běžného moba na rovném kameni přibližně o 2–3 bloky ve vzdálenosti 1,25 bloku od dráhy. Za letu i při nárazu poryv odhazuje tvory do stran a nechává prostor před šípem volný pro přímý zásah.
- Vystřelená lopata vykope zasažený blok. Z travnatého bloku získá běžná lopata hlínu, se Silk Touch celý travnatý blok.
- Náhled a otevřený toulec zobrazují aktivní automatický režim výběru přihrádky. Alt + kolečko jej připomene i při hraní. Ruční režim ponechá náhled bez popisku.
- Obarvený toulec lze vyprat pravým kliknutím na kotel s vodou nebo vhozením dovnitř. Jedna hladina vody smyje všechny barvy a zachová obsah i nastavení.

- Ke dvěma běžným mistrovským obchodům přibude jeden stálý bonus. Se stejnou pravděpodobností šípař nabídne vzor ozubeného hrotu za 12 smaragdů, vzor průrazného hrotu za 12 nebo prastarou sponu toulce za 24. Nabídky se upraví i šípařům ze starších světů.
- Barvivo vystřelené z kuše přebarví obě poloviny volné postele při zásahu do čela i do nohou. Obsazenost se kontroluje na obou polovinách.
- U vystřelených krumpáčů je ověřená stejná kořist jako při ruční těžbě. Fortune násobí výnos podle typu rudy, Silk Touch zachová blok i při posledním použití krumpáče. Vytěžení se počítá střelci. V režimu Adventure se respektuje seznam bloků, které smí vystřelený nástroj těžit.
- Ve střeleckém stole, názvech předmětů, nápovědách a popiscích šípů se používá jednotný název *Pattern*, česky *vzor*. Redstonový vzor dříku se dál vyrábí u pracovního stolu.

## 1.10.1 · Přihrádky toulce a rozbití šípů

- Otevřený toulec ukazuje jednu přihrádku pro každý nastavený oddíl a v ní jeho celkový počet šípů. Měděný toulec v rozložení 1 × 128 tedy ukazuje jeden slot se 128 šípy. Stejně fungují vyšší tiery až do 512 šípů. Kliknutím lze odebrat nejvýš běžný stack, Shift + klik přesune šípy do volného místa v inventáři.
- Prostřední slot receptu na měděný toulec přijímá všech osm měděných řetězů, tedy všechny stupně oxidace s voskem i bez něj.
- Rozbitý šíp při zásahu moba nebo nárazu do bloku zanechá pět drobných úlomků v barvě svého dříku. Při ručním rozebrání na brusném kameni se objeví tři třísky.

## 1.10.0 · Sestavování a rozebírání šípů, zabodnuté šípy a toulce

- Záložka Ammo má ikonu šípu. Začíná jediným slotem. Dřík odkryje hrot a opeření, částečný šíp nabídne doplnění a hotovému šípu lze nasadit větrem posílené opeření nebo použít nákres jeho dříku. Samotná surovina na hrot nebo pírko ve výchozím slotu dál vyrobí čtyři díly.
- Shift + pravé tlačítko se šípem v ruce na brusný kámen rozloží jeden šíp na skutečně osazené díly. Vylepšení a jméno zůstanou na dříku. Obyčejným kliknutím otevřeš brusný kámen a vložením očarovaného šípu odstraníš schopnost z nákresu. Větrem posílené opeření a materiálová vylepšení se zachovají.
- Toulec lze plnit levým kliknutím přímo v inventáři. Vezmi šípy a klikni na toulec, nebo vezmi toulec a klikni na šípy. Nejdřív se doplní přihrádky se stejnou municí včetně vylepšení a potom prázdné přihrádky. Přebytek zůstane na kurzoru nebo ve slotu.
- Šíp, který přežije zásah moba, v něm zůstane viditelně zabodnutý. Po smrti moba vypadne s původním jménem a vylepšeními. Šípy a zachráněné díly se s mobem ukládají. Střely z luku s Infinity a nesbíratelné střely žádnou kořist nevytvoří.
- Když se šíp v mobovi rozbije, dřík zanikne. Hrot a opeření mají každý vlastní šanci vypadnout při smrti moba. Pazourkový hrot má 20 %, železný 60 %, diamantový 90 % a netheritový 100 %. Běžné opeření má 20 % a větrem posílené 50 %. Vypadne přesně ten typ dílu, ze kterého byl šíp vyroben. Šance jsou uvedené i u předmětu.
- Základní diamantový hrot má vybraný dvojkrystalový vzhled C.

## 1.9.1 · Vlastnosti šípu v inventáři

- Po najetí na šíp uvidíš výslednou šanci na rozbití i zachování při dopadu. Dřevěný šíp má 80 % na rozbití, s pryskyřicí 60 %. Endový šíp s pryskyřicí má 0 % na rozbití.
- Popisek obsahuje materiál dříku, hrot, opeření a jejich účinky. U živlových šípů rozlišuje základní schopnost a aktivní nákres. U měděného dříku uvádí šance na blesk podle počasí.
- Kompletní šípy ukazují obsazení materiálových slotů, rozšíření střepem ozvěny, úrovně přidaných materiálů a jejich účinky včetně bonusů, trvání a chování ve vodě. Stejný přehled uvidíš i při najetí na výsledek před odebráním ze stolu.

## 1.9.0 · Vylepšování a návrat šípů

- Na nové boční záložce **Vylepšení** polož vlevo kompletní šíp a vedle něj materiál. Jeden kus materiálu vystačí až na čtyři stejné šípy. Cena se odečte při převzetí výsledku.
- Dřík při dopadu na blok nebo po konečném zásahu tvora rozhoduje o přežití šípu. Dřevo má 20 %, ohnivá a větrná tyč po 35 %, bambus 40 %, kost 50 %, měď 70 % a endová tyč 80 %. Přeživší šíp si uchová výbavu i jméno. Běžná pravidla pro sbírání střel zůstávají v platnosti.
- Pryskyřice přičte 20 procentních bodů k šanci na přežití. Sliz přidá při zásahu Zpomalení na 5 sekund a Oozing na 10 sekund. Obě vylepšení mají jednu úroveň.
- Prismarin I dá šípu ve vodě odpor vzduchu a přidá 10 % poškození proti vodním tvorům. Prismarin II ve vodě ztratí za tick jen 0,1 % rychlosti a bonus vzroste na 25 %. Křemen přidá 10 / 25 % proti tvorům Netheru, ametyst 10 / 15 % proti všem. Různé bonusy k poškození se sčítají.
- Jeden střep ozvěny odemkne druhý slot. Do něj můžeš dát jiný materiál nebo získat druhou úroveň prismarinu, křemene či ametystu. Schopnost dříku získaná z nákresu funguje vedle obou slotů.
- Čtyři větrné náboje v kříži kolem jednoho letového opeření vytvoří jedno větrem posílené opeření. Osm nábojů okolo obyčejného pírka vyrobí čtyři stejné kusy. Při sestavování či výměně opeření ho vlož do pravého slotu na záložce střeliva. Zvyšuje počáteční rychlost o 25 % a prodlužuje dostřel.
- Při výrobě koženého toulce určí prázdný obarvený vak barvu horního a spodního koženého dílu. Popruh a pásky si ponechají svůj původní vzhled. Funguje všech 16 barev i původní recept s přírodním vakem.
- Kostlivci vybírají mezi kostí (60 %), dřevem (25 %), bambusem (10 %) a mědí (5 %). Plenitelé používají dřevo (70 %), kost (20 %) a bambus (10 %). Hrot plenitele je běžný v 50 %, průrazný ve 25 % a ozubený ve 25 % případů. Oba druhy mají při volbě střeliva navíc 20% šanci na Ametyst I.
- Nové nabídky šípaře používají základní ceny uvedené níže. Starší uložené obchody si ponechají cenu a počet využití.

| Úroveň šípaře | Nabídky |
|---|---|
| Nováček | Koupí 15–20 pavučin za smaragd. Za smaragd prodá 8–16 běžných dřevěných šípů s pryskyřicí. |
| Učeň | Koupí 10–15 pírek za smaragd. Luk stojí 2–3 smaragdy. |
| Tovaryš | 1–2 kusy pryskyřice za 2–4 smaragdy a dosavadní nákres ozubeného hrotu. |
| Expert | Redstonový nákres za 10–18 smaragdů a měděný toulec za 4–10 smaragdů. |
| Mistr | Dvě nabídky 8–16 kompletních šípů za 2–6 smaragdů. Hrot je průrazný nebo ozubený, z pazourku nebo železa. Dřík může být dřevěný, měděný, kostěný či bambusový. Prastará spona je zaručený třetí obchod. |

## 1.8.0 · Čtyřbarevné toulce a osm přihrádek

- Na pracovním stole můžeš obarvit až čtyři části toulce současně. Barvivo nahoře patří hornímu dílu, dole spodnímu, vlevo ramennímu popruhu a vpravo páskům. Kovová přezka nebo kožené zapínání si ponechává barvu materiálu.
- První nátěr je tlumenější. Přidáním stejného barviva dosáhneš sytějšího odstínu, jiná barva se přimíchá do vybrané části. Barvy se uchovají s obsahem toulce i při vylepšení na další tier.
- Smaragdový toulec lze na střeleckém stole rozdělit na 8 × 32 a toulec ozvěn na 8 × 64 šípů. Výběr přihrádky i automatické pořadí platí pro všech osm.

- Základní kožený toulec má matnější kůži a zapínání na kožený řemínek. Zlatý toulec se pozná podle světlé kovové přezky i v malém inventářovém slotu.

## Odložené nápady

- Samostatné šipky do kuše. Vrátíme se k nim, až budou mít vlastní herní využití. Luk i kuše zatím sdílejí šípy.

## 1.7.0 · Vylepšování toulců a prastará spona

- Kožený toulec pojme 64 šípů, měděný 128, zlatý 192, smaragdový 256 a toulec ozvěn 512. Ve střeleckém stole lze u každého zvolit jednu, dvě nebo čtyři stejně velké přihrádky. Větší přihrádky používají víc inventářových slotů pro stejný druh šípu.
- Čtyři nové recepty v pracovním stole přenesou šípy, jméno a způsob výběru munice. Měděný toulec spojí dva kožené a podle potřeby přeskupí přihrádky. Pokud se střelivo nevejde, recept se nenabídne.
- Měděný stupeň vyžaduje tři měděné ingoty, měděný řetěz, dva kožené toulce a tři kůže. Zlatý stupeň přidá k měděnému toulci čtyři zlaté ingoty, dvě endové perly a dvě kůže.
- Na smaragdový stupeň je potřeba zlatý toulec, tři smaragdy, dvě endové perly, dvě fantomové membrány a jedno Enderovo oko. Do toulce ozvěn patří smaragdový toulec, tři střepy ozvěny, dvě Enderovy oči, dvě fantomové membrány a prastará spona toulce.
- Každý mistr šípař získá ke svým běžným obchodům jednu nabídku prastaré spony. Základní cena je 24 smaragdů. Obchod získají i existující mistři při načtení vesničana.
- Barva přezky označuje materiál toulce. Vyobrazení šípů na ikoně odpovídá zaplnění příslušného tieru.
- Střelbu nástroji z kuše hráči odemkne pokrok **Two Birds, One Arrow** a střelbu barvivy pokrok **Who's the Pillager Now?**. U předem nabité kuše rozhoduje pokrok střelce.
- Pokus o použití zamčeného předmětu zobrazí střelci krátkou nápovědu nad hotbarem. Při získání pokroku uvidí jen daný hráč kartičku s ikonou odemčené munice.
- Kožený toulec se vyrábí na pracovním stole ze čtyř kůží, dvou vláken a jednoho prázdného vaku. Vak patří doprostřed, vlákna po jeho stranách a kůže nad něj a do celé spodní řady.
- Železné hroty mají vybraný vzhled B se svinutou tulejkou ve všech třech tvarech.
- Samostatný diamantový ozubený hrot používá vybranou ikonu D1 s širokými rameny a kresbou dvojkrystalu.
- Diamantový průrazný hrot má vybranou ikonu P1 s dlouhou fazetou.
- Všechny tři netheritové hroty mají tvar N14, příčné pláty z N10 a krátkou zlatou žilku ve spáře mezi pláty. Tmavý okraj zvýrazňuje špičku i zářezy mezi háky. Stejný kontrast a dvoupixelovou žilku mají i malé hroty na šípu, v luku a kuši i za letu.

## 1.6.1 · Nástroje z kuše, hroty a kreativní inventář

- Nabití přemístí jeden skutečný nástroj z opačné ruky do kuše v survivalu i kreativu. Kuše uchová jeho jméno, očarování a opotřebení. Multishot stále vystřelí jediný nástroj.
- Zásah sekerou vytěží zasažený blok kmene. Dřevo i použitá sekera vypadnou na místě. Těžbu, kořist, opotřebení a případné rozbití nástroje vyhodnocuje hra jako při běžné těžbě v survivalu. Platí to i pro skutečný nástroj nabitý v kreativu.
- Vystřelený nástroj se za letu otáčí ve směru letu a používá vlastní model předmětu včetně vzhledu z resource packů.
- Kuše přijímá nástroje zařazené do tagů `minecraft:axes`, `minecraft:pickaxes`, `minecraft:shovels` a `minecraft:hoes`. Další těžební nástroje může mod nebo datapack přidat do `meow_fletching:crossbow_tools`. Uplatní se vlastní těžební pravidla nástroje, tagy těžitelných bloků, požadovaný stupeň nástroje i tabulka kořisti bloku.
- Samostatné ikony hrotů mají ručně kreslené siluety na mřížce 16×16. Základní pazourkový hrot si zachoval vybraný tvar P2. Oba speciální pazourkové hroty zesílily a jsou viditelně štípané. Železo má rovné ostří s tmavým obrysem, diamant kosočtvercový výbrus a netherit rudou runu a vykrojení u násady. [Všech dvanáct ikon](Vydani/Nahledy/Hroty-1.6.1.png)
- V kreativním inventáři jsou dvě záložky. **Meow – Lučištnické vybavení** obsahuje stůl, toulec, letku, hroty a nákresy. **Meow – Šípy** obsahuje kompletní a rozpracované šípy včetně vylepšených variant.

## 1.6.0 · Materiály šípů, nákresy a střelba předměty z kuše

Minecraft Java 26.3 · Fabric · 28. 11. 2026

- Střelecký stůl přijímá na hroty pazourek, železný ingot, diamant a netheritový ingot. Každý má tři tvary. Nákres průrazu nebo ozubení platí pro všechny čtyři materiály. Z jednoho kusu vyrobíš čtyři hroty, přímá výroba z celých surovin dá šest šípů. Pracovní bonus k poškození vůči pazourku je 15 % u železa, 30 % u diamantu a 50 % u netheritu.
- Kost a bambus můžeš použít místo tyčky. Mají vlastní vzhled v inventáři, na luku i za letu a stejné letové vlastnosti jako dřevo.
- Při nabíjení kuše podrž v opačné ruce nástroj, barvivo, zlatou pampelišku, zkušební klíč, pochodeň, redstonovou pochodeň, sazenici nebo osivo. Kuše nabije jeden předmět i s očarováním Multishot. Nástroj při dopadu použije svou obvyklou akci nebo vytěží vhodný blok. Zbylý předmět po dopadu sebereš ze země.

- Když štítem vykryješ šíp s průrazným hrotem, má 50% šanci způsobit půl srdce poškození i přes zbroj. Zlatá absorpční srdce ho pohltí jako první. Po vykrytí můžeš hned zaútočit.

- Kreativní záložka **Meow – Lučištnictví** (anglicky **Meow – Archery**) má ikonu toulce. Obsahuje střelecký stůl, součástky, jednotlivé druhy šípů a toulec.
- Ve střeleckém stole vlož do levého slotu **1 pazourek** a zvol tvar pro **4 hroty**. Základní tvar znáš od začátku. Nákres ozubeného hrotu může nabídnout šípař na třetí úrovni za 12 smaragdů. Nákres průrazného hrotu má 35% šanci v truhle základny nájezdníků. Svitek vlož do boční záložky **Nákresy**. Výrobu tím zpřístupníš všem hráčům u tohoto stolu. Svitek lze přenést do jiného stolu. Rozbitý stůl uložené svitky vyhodí. Dříve naučené nákresy se při prvním otevření stolu vrátí hráči jako předměty.
- Doprostřed můžeš vložit také **Blaze Rod** nebo **End Rod**. Jedna tyč vydá čtyři dříky. Z celé tyče, pazourku a pírka vyrobíš šest šípů zvoleného tvaru. Materiál dříku se projeví v inventáři, na luku a kuši i za letu.
- Šíp s ohnivým dříkem zapálí zasaženého tvora i vhodné místo dopadu. S vylepšením **Žhavá stopa** má za každý blok letu 20% šanci uvolnit oharek. Ten může dopadnout až o čtyři bloky níž a podpálit trávník nebo hořlavý povrch. Endový dřík letí bez gravitace a zasáhne i Endermana. Vylepšení **Zásah trhlinou** okamžitě zasáhne zaměřený cíl do 32 bloků, pokud je nad cílem místo.
- Ohnivý svitek má 30% šanci v truhle netherové pevnosti a endový stejnou šanci v truhle endového města. Do slotu nad šipkou ve stole s odpovídajícím nákresem vlož **3 lapisy**, doprostřed příslušnou tyč nebo až čtyři připravené dříky či šípy. Slot na lapis se objeví po vložení vhodné tyče, dříku nebo šípu, pokud je ve stole jeho nákres. Při vyjmutí materiálu či nákresu se zbylý lapis vrátí hráči. Odebrání výsledku stojí **2 úrovně XP**. Vylepšené dříky mají lesk a vlastnost zůstává i po dokončení a sebrání vystřeleného šípu.
- Z tyče větrníka (**Breeze Rod**) vyrobíš čtyři větrné dříky. Při zásahu tvora nebo bloku šíp vyvolá poryv větrníkovy nálože. Nákres **Boční vítr** má 30% šanci ve vstupní truhle zkušební komory. Vylepšený šíp za letu každý tick odtlačuje tvory v dosahu dvou bloků, dokud jsou poblíž střely. Zanechává stopu větru a působí na něj poloviční gravitace.
- Z hromosvodu vyrobíš **4 měděné dříky**, nebo s pazourkem a pírkem rovnou **6 šípů**. Pod otevřeným nebem může při zásahu moba nebo jiné entity udeřit blesk. Zásah bloku hod na blesk přeskočí. Šance podle místa zásahu je **5 % za jasna či v suchém biomu, 15 % při sněžení, 35 % při dešti a 50 % za bouřky se srážkami**.
- Nákres **Redstonový impulz** vyrobíš na pracovním stole. Do horní řady dej papír mezi dvě redstonové pochodně, doprostřed hotový šíp mezi dva měděné ingoty a dolů tři redstonové bloky. Šíp musí mít dřík, hrot i opeření. Hodí se také spektrální šípy, šípy s lektvarem a vylepšené šípy. Hotový nákres ulož do střeleckého stolu a vlož hromosvod, měděný dřík nebo šíp. Do slotu nad šipkou patří **3 redstonové prášky**. Za **2 úrovně** vylepšíš až 4 kusy. Zásah bloku vytvoří na jednu sekundu signál síly 15 i pod střechou, bez ohledu na blesk.
- Pro jeden hotový šíp vlož vybraný hrot vlevo a opeřený dřík doprostřed. Hrot můžeš nasadit také na holý dřík a opeření přidat později. Jeho vzhled se projeví i při napnutí luku, nabití kuše a za letu.
- Ozubený hrot dává až dvojnásobné poškození proti nechráněnému cíli. Jeho bonus plynule slábne podle toho, kolik poškození pohltí zbroj. Průrazný hrot má 55 % základního poškození a zbroj na něj uplatní 35 % své běžné redukce. Při zásahu dřevěným šípem z dispenseru za 4 HP před zbrojí padne zombie bez výstroje po 6 základních, 3 ozubených nebo 10 průrazných zásazích. V plném neočarovaném netheritu potřebuje 26 základních, 32 ozubených nebo 13 průrazných zásahů.
- Toulec s mosaznou přezkou ukazuje jednu letku od prvního šípu, dvě od 22 a tři od 43. Plnější toulec má šípy uložené rovnoběžně.
- Přihrádky v náhledu, otevřeném toulci a střeleckém stole mají zapuštěné kožené kapsy se šitým lemem. Vybraná přihrádka s mosaznou přezkou má plný jas. Ostatní přihrádky i se šípy jsou zastíněné. Stejný výběr vidíš v otevřeném toulci, v náhledu ve stole a inventáři i nad hotbarem.
- U toulce se dvěma nebo čtyřmi přihrádkami můžeš ve stole vybrat **Ručně**, **Postupně** nebo **Nejplnější** jedním kliknutím. Režim uložený ve vloženém toulci poznáš podle tmavě hnědého pozadí a světlého názvu. Každá volba má při najetí vlastní vysvětlení.
- Základní pazourkový hrot používá vybraný tvar **P2**. Průrazný i ozubený hrot mají stejnou paletu pazourku a jako samostatná součástka větší ikonu. Na sestaveném šípu mají původní velikost.
- Nákres **Průraz** nese znak rozštípnutého štítu. Nákres **Tržná rána** poznáš podle srdce se zářezem.
- Samotný dřík i jeho opeřená varianta mají seříznutou špičku. Je vidět v inventáři, na zbrani i za letu u všech materiálů.
- Jakmile endový šíp ve vzduchu zpomalí pod **0,20 bloku za tick**, spadne jako jeden předmět se stejným hrotem, opeřením i vlastním názvem. Projektily, které hra nedovoluje sebrat v survivalu, při zpomalení zaniknou.
- Samotné kolečko při hraní přepíná rychlou lištu i s toulcem v ruce. **Alt + kolečko** vybírá přihrádku přednostního toulce v ručním režimu. V inventáři stejná zkratka ovládá toulec pod kurzorem. Klávesa **V** dál funguje u uloženého toulce.

## 1.5.0 · Přenosný toulec a výběr munice

Minecraft Java 26.3 · Fabric · Java 25

### Toulec v ruce

- Pravým kliknutím otevřeš toulec v hlavní i vedlejší ruce. Šípy vkládáš přímo do jeho přihrádek. Pravý klik na hromádku odebere polovinu a Shift‑klik přesune šípy mezi toulcem a inventářem. Přebývající šípy zůstanou na kurzoru nebo v inventáři.
- Každé rozložení pojme **64 šípů**. Vyber si **1×64**, **2×32** nebo **4×16**. Do každé přihrádky můžeš dát jiný druh šípu, včetně spektrálních a šípů s účinkem.
- Starý toulec **3×16** získá prázdnou čtvrtou přihrádku. U **4×8** vzroste kapacita každé přihrádky na 16. Šípy, jejich vlastní názvy a vybraná přihrádka se zachovají.
- Při najetí na běžný toulec v inventáři vidíš jeho jméno, ikony šípů a počty. Zlatý rámeček označuje přihrádku pro další výstřel.

### Jak přepínat šípy v ručním režimu

| Kde je toulec | Ovládání |
|---|---|
| V hlavní nebo vedlejší ruce | Kolečko přepíná přihrádky oběma směry, i přes poslední zpět na první. |
| V otevřeném toulci | Najeď na řadu přihrádek a otoč kolečkem. |
| Pod kurzorem v inventáři | Kolečko mění výběr právě v tomto toulci. U uloženého toulce funguje také V. |
| Uložený v inventáři při hraní | Klávesa **V** přepne přihrádku přednostního toulce. Kolečkem můžeš dál měnit předmět v rychlé liště. Klávesu si můžeš přenastavit v ovládání hry. |

### Dvě různá nastavení výběru

**Který toulec použít** nastavíš v **Nastavení → Toulce…**. Volba se ukládá do tvého herního profilu a platí pro luk i kuši. Toulec v ruce má při střelbě přednost, pokud z něj lze vzít šíp. Pro ostatní toulce máš tři možnosti.

| Volba | Odkud se bere další šíp |
|---|---|
| Nejdřív rychlá lišta *(výchozí)* | Nejdřív z toulců na liště, potom z hlavního inventáře. |
| Nejdřív hlavní inventář | Nejdřív ze tří řad batohu, potom z rychlé lišty. |
| Toulec s nejvíce šípy | Rozhoduje součet šípů ve všech přihrádkách použitelného toulce. Při shodě vyhraje dřívější slot. |

**Ze které přihrádky střílet** nastavíš na **střeleckém stole → Toulec**. Vlož konkrétní toulec, nastav dvě nebo čtyři přihrádky a tlačítkem pod rozložením vyber režim. Volbu si pamatuje předmět, takže každý toulec může fungovat jinak.

| Režim | Chování |
|---|---|
| Šípy z vybrané přihrádky *(výchozí)* | Výběr určuješ kolečkem nebo klávesou V. Je-li vybraná přihrádka prázdná, hra při střelbě zkusí další použitelný toulec. |
| Šípy postupně od první | Nejdřív vystřílí první neprázdnou přihrádku zleva a pak pokračuje doprava. |
| Šípy z nejplnější přihrádky | Před každým výstřelem nebo nabitím kuše se znovu porovnají hromádky. Při shodě se bere z té víc vlevo. |

Když žádný toulec nemůže dodat šíp, hra použije dostupnou volnou munici podle běžných pravidel Minecraftu. Již nabitá kuše si ponechá nabitý šíp.

### Střelecký stůl

- Hlavní panel zůstává uprostřed obrazovky při přepnutí záložky i po změně velikosti okna. **Munice** a **Toulec** jsou připojené zleva. V úzkém okně se zobrazí jako ikony s názvem při najetí.
- Záložka **Toulec** ukazuje obsah a nastavuje rozložení i režim střelby. Samotné přesouvání šípů probíhá v přenosném toulci. Změna na menší počet přihrádek se povolí, když se obsah vejde bez smíchání různých šípů.

### Co vyzkoušet po aktualizaci

- [ ] Otevři uložený toulec ze staršího světa. Zkontroluj počty, vlastní názvy šípů a vybranou přihrádku, zvlášť u starého 3×16 nebo 4×8.
- [ ] Na stole nastav 2×32. Venku otevři toulec pravým kliknutím, vlož dva druhy šípů a vyzkoušej kolečko při držení i V po uložení do inventáře.
- [ ] Nastav odběr z nejplnější přihrádky. Dej vlevo **2 obyčejné šípy** a vpravo **3 spektrální**. První výstřel bude spektrální. Při shodě 2 a 2 bude druhý obyčejný. V režimu „postupně od první“ bys naopak začal oběma obyčejnými.
- [ ] Dej jeden toulec do rychlé lišty a druhý s jinými šípy do batohu. Podrž luk a změň prioritu v nastavení. Potom ověř přednost toulce ve vedlejší ruce a přechod na další po vyprázdnění.
- [ ] Nabij kuši, změň vybranou přihrádku a vystřel. Právě nabitý šíp se má změnit až při dalším nabití.
- [ ] Otevři obě záložky stolu a změň velikost okna. Střed hlavního panelu má zůstat ve středu obrazovky.

**Grafika k výběru.** Čtyři návrhy toulce (A–D) a čtyři návrhy hrotu (1–4) jsou zatím samostatné náhledy na mřížce 16×16. Verze 1.5.0 používá dosavadní ikony. [Srovnávací tabule](Navrhy-toulcu-a-hrotu/Vyber-toulcu-a-hrotu.png)

## Předchozí vydání

| Verze | Minecraft Java | Co přibylo a co stojí za vyzkoušení |
|---|---|---|
| **1.4.0** | 26.3 | Boční záložky **Munice** a **Toulec**. Stůl nabízel rozložení 1×64, 2×32, 3×16 a 4×8. V inventáři přibyl grafický náhled přihrádek s ikonami, počty a zvýrazněným výběrem. Po přepnutí klávesou V se výběr krátce ukázal i nad rychlou lištou. |
| **1.3.0** | 26.3 | První kožený toulec. Vyráběl se na běžném pracovním stole ze čtyř kůží a jednoho vlákna. Na střeleckém stole vznikly záložky pro šípy a toulce. Toulec se tam plnil a přepínal mezi 1×64 a 3×16. Klávesou V se vybírala přihrádka pro luk i kuši. Prázdné vstupy pro výrobu šípů ukazovaly ztlumené ikony součástek. |
| **1.2.0** | 26.3 | Výsledek výroby se začal zobrazovat hned po vložení surovin a výroba se dokončila jeho odebráním. Sloty dostaly pořadí **hrot vlevo, dřík uprostřed, opeření vpravo** a obrázkové nápovědy. Obyčejný šíp získal stejný výtvarný styl jako částečné šípy v inventáři, ve zbrani i za letu. Opeření bylo přejmenováno na **Zastřižená letka**. Balíček pro Modrinth přidal upravitelné **Meow – Živé textury** pro zkoušení změn po znovunačtení zdrojů. |
| **1.1.0** | 26.3 | Převod modu z Minecraftu 1.21.1 na 26.3, Fabric Loader 0.20.1 a Javu 25. K dispozici byl také importní balíček pro Modrinth App. |
| **1.0.2** | 1.21.1 | Opravený směr opeření na ikoně opeřeného dřevěného šípu ve všech třech výtvarných variantách. |
| **1.0.1** | 1.21.1 | Přepracované pixelové dříky ve stylu vybrané varianty A. Přibyly volitelné vzhledy B (odkorněný) a C (s kůrou). Částečné šípy dostaly vlastní podobu za letu, v nataženém luku i v nabité kuši. Sloty stolu byly přehledněji označené. |
| **1.0.0** | 1.21.1 | První funkční střelecký stůl na Fabricu. Vyráběl dříky, pazourkové hroty, opeření a nedokončené šípy. Suroviny šlo rozdělit na čtyři součástky a šípy postupně dokončovat. Přímá výroba z tyčky, pazourku a pírka dávala **6 obyčejných šípů**. |

**Dva testy původní výroby a střelby**

1. Na střeleckém stole zkus **1 tyčku + 1 pírko → 4 opeřené dřevěné šípy**. Přidáním **1 celého pazourku ke všem čtyřem** vzniknou 4 obyčejné šípy. Předem připravený hrot naopak stačí k dokončení jednoho kusu.
2. Porovnej dřevěný šíp, opeřený dřevěný šíp a neopeřený pazourkový šíp. Bez hrotu je zásah za polovinu poškození. Bez opeření je počáteční rychlost 75 % a rozptyl dvojnásobný. Hrot a opeření tedy můžeš zkoušet nezávisle.
