# GymClub

Aplikacja konsolowa dla klubu fitness: karnety, zapisy na zajęcia grupowe, listy oczekujące i anulowanie zapisów.

## Wymagania

- Java 21 (JDK)
- Maven 3.9+

## Budowanie aplikacji

```
mvn clean package
```

## Uruchomienie

```
mvn compile exec:java
```

## Uruchomienie testów

```
mvn test
```

## Struktura projektu

| Pakiet                      | Odpowiedzialność                                                                                 |
|-----------------------------|--------------------------------------------------------------------------------------------------|
| `pl.gymclub.domain`         | Encje, obiekty wartości, agregaty, interfejsy repozytoriów, reguły biznesowe |
| `pl.gymclub.application`    | Serwisy przypadków użycia, które koordynują pracę modelu domeny                                  |
| `pl.gymclub.infrastructure` | Implementacje repozytoriów, powiadomienia                                                        |
| `pl.gymclub.ui`             | Interfejs konsolowy                                        |