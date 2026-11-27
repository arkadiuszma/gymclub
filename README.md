# GymClub

Aplikacja konsolowa dla klubu fitness. Członkowie kupują karnety i zapisują się na zajęcia
grupowe z ograniczoną liczbą miejsc. Aplikacja pilnuje reguł biznesowych: ważności karnetu,
limitu miejsc, listy oczekujących, okna anulowania, kolizji terminów i blokady zapisów po
nieobecnościach.

## Wymagania

- Java 21 (JDK)
- Maven 3.9 lub nowszy

## Budowanie

```
mvn clean package
```

## Uruchomienie

```
mvn compile exec:java
```

Dane są przechowywane w pamięci i przy każdym starcie ładowane na nowo (dane demonstracyjne).

## Testy

```
mvn test
```

W projekcie są testy jednostkowe (JUnit 5, AssertJ) oraz scenariusze BDD w klasie
`GymClubScenariosTest` (pakiet `pl.gymclub.scenarios`).

## Formatowanie kodu

Kod jest formatowany wtyczką Spotless (Google Java Format, styl AOSP):

```
mvn spotless:apply   # formatuje pliki
mvn spotless:check   # tylko sprawdza formatowanie
```

## Jak korzystać z aplikacji

Po uruchomieniu wyświetla się menu:

1. Zapisz członka na zajęcia
2. Anuluj zapis na zajęcia
3. Kup karnet
4. Oznacz nieobecność na zajęciach
0. Wyjście

Wybór robisz, wpisując numer z listy. Wpisanie `0` cofa o krok. Niepoprawny wybór (tekst
lub liczba spoza zakresu) jest zgłaszany, a program pyta ponownie. Błędy wynikające z reguł
biznesowych są pokazywane jako czytelny komunikat, a aplikacja się nie zatrzymuje.

### Dane demonstracyjne

| Członek | Karnet |
|---|---|
| Jan Kowalski | miesięczny |
| Anna Nowak (student) | pakiet 10 wejść |
| Piotr Zieliński | brak karnetu |

| Zajęcia | Termin | Uwagi |
|---|---|---|
| Joga | jutro 18:00 | tylko jedno miejsce, drugi zapis trafia na listę oczekujących |
| Pilates | pojutrze 10:00 | 10 miejsc |
| Crossfit | jutro 18:30 | nakłada się na jogę (kolizja terminów) |
| Spinning | wczoraj 18:00 | już się odbyły, Jan i Anna są zapisani (do oznaczania nieobecności) |

Przykładowe ścieżki do wypróbowania:

- Piotr nie ma karnetu, więc zapis jest odrzucony. Po zakupie karnetu (opcja 3) zapis się udaje.
- Jan zapisuje się na jogę, potem Anna trafia na listę oczekujących. Gdy Jan anuluje zapis,
  Anna dostaje miejsce i powiadomienie w konsoli.
- Jan zapisany na jogę nie może zapisać się na crossfit (kolizja terminów).

## Przypadki użycia i reguły biznesowe

**Zapis na zajęcia**
- członek ma karnet aktywny w dniu zajęć (czasowy: w okresie ważności; pakietowy: także
  z wolnymi wejściami),
- członek nie ma blokady zapisów i nie jest już zapisany na te zajęcia,
- zajęcia jeszcze się nie rozpoczęły i nie nakładają się na inne, na które jest zapisany,
- gdy brakuje miejsc, członek trafia na listę oczekujących,
- zapis z karnetem pakietowym zużywa jedno wejście.

**Anulowanie zapisu**
- anulowanie co najmniej 2 godziny przed zajęciami zwraca wejście do pakietu, późniejsze
  nie zwraca,
- zwolnione miejsce dostaje pierwsza osoba z listy oczekujących i jest o tym powiadamiana,
- nie można anulować po rozpoczęciu zajęć ani zapisu, którego się nie ma.

**Zakup karnetu**
- karnet miesięczny (ważny miesiąc) kosztuje 120,00 zł, pakiet 10 wejść (ważny trzy
  miesiące) kosztuje 150,00 zł,
- student płaci o 20% mniej.

**Nieobecności**
- nieobecność można oznaczyć dopiero od chwili rozpoczęcia zajęć, tylko zapisanej osobie
  i tylko raz,
- trzecia i każda kolejna nieobecność w miesiącu blokuje zapisy na 7 dni.

## Struktura projektu

| Pakiet | Zawartość |
|---|---|
| `pl.gymclub.domain` | encje (`Member`, `Pass`, `TimePass`, `EntryPackPass`), agregat `ClassSession`, obiekty wartości (`Money`, `ValidityPeriod`, `ClassTime`, identyfikatory), interfejs `IRepository`, fabryka `PassFactory`, strategie cennika, zdarzenia i wyjątki domenowe. Nie zależy od innych pakietów. |
| `pl.gymclub.application` | serwisy przypadków użycia (`EnrollmentService`, `CancellationService`, `AbsenceService`), łańcuch kontroli zapisu, wydawca zdarzeń |
| `pl.gymclub.infrastructure` | `InMemoryRepository`, `PromotionNotifier` |
| `pl.gymclub.ui` | menu konsolowe, akcje menu, dane demonstracyjne, klasa startowa `GymClubApplication` |

Obiekty są składane ręcznie w `GymClubApplication` (bez kontenera wstrzykiwania zależności).

## Zastosowane wzorce i techniki

- **Łańcuch zobowiązań:** kontrole przed zapisem (`EnrollmentCheck`, `MemberBlockCheck`,
  `ActivePassCheck`, `TimeCollisionCheck`).
- **Strategia:** cenniki (`IPricingStrategy`, `StandardPricing`, `StudentPricing`).
- **Obserwator:** `DomainEventPublisher`, `IDomainEventListener`, `PromotionNotifier`.
- **Fabryka:** `PassFactory`.

## Znane uproszczenia

- Zakup zawsze tworzy nowy karnet od dnia dzisiejszego (nie ma przedłużania w menu).
- Zwrot wejścia trafia do pierwszego pasującego pakietu, bo zapis nie pamięta, z którego
  karnetu zużyto wejście.
- Rezygnacja z listy oczekujących nie jest zaimplementowana.
- Dane nie są zapisywane na dysku