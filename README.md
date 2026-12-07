# Pokladna Simulator

Absolventská práce: simulátor pokladní v obchodě, napsaný v Javě (Swing).

Zákazníci posílají zboží po pásu a ty ho markuješ, zadáváš kódy, vybíráš platbu kartou nebo hotově a vracíš peníze. Za každou směnu dostaneš hodnocení a bonus. Za vydělané peníze si v obchodě koupíš vylepšení a hudbu.

## Funkce

- tři obtížnosti (Lehká, Normální, Těžká) určující startovní peníze, trpělivost zákazníků, cíl směny a srážku za chybnou kontrolu dokladu
- interaktivní tutoriál pro první směnu
- pás se zbožím, pokladní displej s vyhledáváním zboží a vracení peněz
- karta zákazníka s náhodnou fotkou, ukazatelem spokojenosti a místem pro chat
- souhrn na konci směny s hvězdami (1–3), bonusem a zbožím, které přibude v další směně
- zboží se nekupuje, po každé směně se přidává podle plánu v `smeny.txt` (včetně speciálních směn)
- obchod s vylepšeními a hudbou
- konverzace zákazníků v `zakaznici/zakaznici.txt`, které se dají odemknout koupí vylepšení (`konverzace2_vylepseni=PLATBA_KARTOU`)
- pás se přizpůsobí velikosti okna (i celé obrazovce) a drží stejnou rychlost
- ukládání a načítání her, a to i uprostřed rozehrané směny
- statistiky a nastavení (hlasitost se ukládá do `nastaveni.cfg`)

## Plán směn (`smeny.txt`)

Soubor `src/main/resources/smeny.txt` určuje, které zboží je v jaké směně k dispozici. Každý blok `[N]` popisuje směnu N:

```
[20]
nazev=Eidamová směna
pridat=63
jen=29
cil=1.0
```

- `pridat` přidá zboží do nabídky od této směny dál (ID jsou ve `zbozi.txt`)
- `jen` vytvoří speciální směnu: jen v ní bude v nabídce pouze toto zboží
- `nazev` je název směny, `cil` násobí cíl tržby (u malé nabídky levného zboží ho zmenši, ať směna není moc dlouhá)
- `zakaznici=1:70,2:30` určí, kteří zákazníci chodí a s jakou šancí v procentech (číslo je blok ve `zakaznici.txt`). Platí od této směny dál, dokud to nepřepíše další směna. Prázdné `zakaznici=` vrátí všechny se stejnou šancí.
- `zakaznici_jen=2:100` totéž jen pro tu jednu směnu

Soubor se načítá při spuštění hry. Cíle tržby jsou od 2. směny poloviční oproti původním.

## Ovládání

| Klávesa | Akce |
| --- | --- |
| Mezerník | posune položku na pásu |
| Číslice / numerická klávesnice | zadávání na displej pokladny |
| Enter | potvrzení |
| Backspace | smazání znaku |

Ostatní se ovládá myší.

## Spuštění

Potřebuješ JDK 16 nebo novější.

Přes Maven:

```
mvn compile exec:java -Dexec.mainClass=cz.pokladna.simulator.ui.Menu
```

Nebo z IDE (IntelliJ IDEA / VS Code) spusť třídu `cz.pokladna.simulator.ui.Menu`.

## Struktura

- `cz.pokladna.simulator.model` obsahuje herní logiku a data (stav hry, zboží, souhrn směny)
- `cz.pokladna.simulator.io` řeší ukládání her, nastavení a zvuky
- `cz.pokladna.simulator.ui` obsahuje okna, menu a herní obrazovku
- `src/main/resources` obsahuje obrázky, zvuky a fotky zákazníků (`zakaznici/zakaznikN.png`)
