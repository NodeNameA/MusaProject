# Budżetówka – aplikacja do finansów osobistych (Android)

## Projekt zaliczeniowy - Adam Moskała 97141

Aplikacja do rejestrowania przychodów i wydatków, kategoryzowania ich, pilnowania miesięcznych limitów i eksportu danych. Działa w pełni offline (dane lokalne w SQLite/Room).

## 1. Cel i zakres
Użytkownik dodaje transakcje (przychód/wydatek), przypisuje je do kategorii, przegląda je miesiącami, wyszukuje i filtruje, ustawia limity miesięczne na kategorie i sprawdza statystyki wydatków. Dane można wyeksportować do CSV.

## 2. Wymagania

### Funkcjonalne
| # | Wymaganie | Realizacja |
|---|-----------|-----------|
| F1 | CRUD transakcji | ekran listy + formularz dodawania/edycji, usuwanie z opcją „Cofnij” |
| F2 | CRUD kategorii | ekran Kategorie (dialog dodaj/edytuj, usuwanie) |
| F3 | Walidacja formularzy | kwota (format, > 0), kategoria wymagana, notatka ≤ 100 zn., nazwa kategorii (unikalna, ≤ 30 zn.), limit |
| F4 | Min. 4 ekrany | Transakcje, Dodaj/Edytuj, Statystyki, Kategorie, Ustawienia |
| F5 | Nawigacja ze stanem | Navigation Compose, dolny pasek z zachowaniem stanu zakładek |
| F6 | Trwałość danych | Room (SQLite), DataStore (ustawienia) |
| F7 | Obsługa błędów | komunikaty Snackbar, błędy pól formularza, obsługa wyjątków bazy |
| F8 | Budżety miesięczne | limit na kategorię, pasek postępu i ostrzeżenie o przekroczeniu |
| F9 | Wyszukiwanie i filtrowanie | pole wyszukiwania + filtr kategorii, przełącznik miesiąca |
| F10 | Eksport danych | CSV przez systemowy wybór pliku (Storage Access Framework) |
| F11 | Ustawienia | motyw: systemowy / jasny / ciemny (DataStore) |

### Niefunkcjonalne
- Material Design 3, kolory dynamiczne (Android 12+), tryb ciemny.
- Responsywność: treść ograniczona do 640 dp i wyśrodkowana, przewijane formularze.
- Odporność na zmianę konfiguracji: stan w ViewModelach / `rememberSaveable`.
- Brak operacji bazodanowych w wątku głównym (Coroutines + Flow, Room `suspend`/`Flow`).
- Dostępność: opisy ikon (`contentDescription`), role elementów (RadioButton), kontrast z motywu M3.
- Rozbudowywalność: warstwy data / ui, wstrzykiwanie zależności przez fabrykę ViewModeli.

## 3. Architektura (MVVM)

```mermaid
flowchart LR
    subgraph UI["ui (Jetpack Compose)"]
        S[Screens]
        VM[ViewModels<br/>StateFlow + Channel]
    end
    subgraph DATA["data"]
        R[FinanceRepository]
        SR[SettingsRepository<br/>DataStore]
        DB[(Room: AppDatabase<br/>DAO)]
    end
    S -->|zdarzenia| VM
    VM -->|uiState| S
    VM --> R
    VM --> SR
    R --> DB
```

- `ui/` – ekrany Compose (bezstanowe) i ViewModele; stan jako `StateFlow`, jednorazowe komunikaty przez `Channel`.
- `data/` – `FinanceRepository` (jedyne źródło prawdy), `SettingsRepository`, Room (`data/local`).
- `util/` – `Validators` (czysta logika walidacji), `CsvExporter`, formatowanie kwot/dat.
- `MusaApp` tworzy repozytoria, a `AppViewModelProvider` wstrzykuje je do ViewModeli (ręczne DI).
- Kwoty przechowywane w groszach (`Long`) – bez błędów zaokrągleń.

## 4. Baza danych

```mermaid
erDiagram
    CATEGORIES ||--o{ TRANSACTIONS : "categoryId (RESTRICT)"
    CATEGORIES {
        long id PK
        string name "unikalna"
        long budgetCents "nullable, limit miesięczny"
    }
    TRANSACTIONS {
        long id PK
        string type "INCOME | EXPENSE"
        long amountCents
        long categoryId FK
        long date "epochDay"
        string note
    }
```

Wersja bazy: 2. Migracja 1→2 dodaje kolumnę `budgetCents` (zachowuje dane). Usunięcie kategorii z transakcjami jest blokowane (klucz obcy RESTRICT) i kończy się komunikatem dla użytkownika.

## 5. Diagram przypadków użycia

```mermaid
flowchart LR
    U((Użytkownik))
    U --- A[Dodaj / edytuj / usuń transakcję]
    U --- B[Przeglądaj miesiące]
    U --- C[Wyszukaj i filtruj]
    U --- D[Zarządzaj kategoriami]
    U --- E[Ustaw limit kategorii]
    U --- F[Zobacz statystyki i przekroczenia]
    U --- G[Eksportuj do CSV]
    U --- H[Zmień motyw]
```

## 6. Zrzuty ekranu
| Transakcje | Formularz | Statystyki |
|---|---|---|
| ![](docs/screenshots/transakcje.png) | ![](docs/screenshots/formularz.png) | ![](docs/screenshots/statystyki.png) |

| Kategoria z limitem | Ustawienia | Motyw |
|---|---|---|
| ![](docs/screenshots/kategoria-limit.png) | ![](docs/screenshots/ustawienia.png) | ![](docs/screenshots/motyw.png) |


## 7. Technologie
- Kotlin 2.2, Jetpack Compose + Material 3
- Navigation Compose
- Lifecycle ViewModel
- Kotlin Coroutines / Flow
- Room (KSP)
- DataStore Preferences
- JUnit 4
- kotlinx-coroutines-test
- Compose UI Test.

## 8. Bezpieczeństwo i obsługa błędów
- Walidacja wszystkich danych wejściowych (`Validators`), limity długości pól.
- `android:allowBackup="false"` – dane nie trafiają do kopii zapasowych w chmurze.
- Brak uprawnień sieciowych i dostępu do pamięci; eksport tylko przez wybór pliku przez użytkownika (SAF).
- Eksport CSV neutralizuje formuły arkusza (`=`, `+`, `-`, `@`) i poprawnie cytuje pola.
- Parametryzowane zapytania Room (brak SQL injection), wyjątki bazy łapane w ViewModelach i raportowane w UI.


## 9. Testy
```powershell
.\gradlew.bat :app:testDebugUnitTest          # testy jednostkowe (JVM)
.\gradlew.bat :app:connectedDebugAndroidTest  # testy UI na emulatorze/urządzeniu
```

| Zestaw | Zakres | Wynik |
|--------|--------|-------|
| `ValidatorsTest` (4) | parsowanie kwot, walidacja kategorii, limit opcjonalny | ✔ |
| `CsvExporterTest` (2) | format CSV, cytowanie, ochrona przed formułami | ✔ |
| `ViewModelsTest` (7) | walidacja i zapis formularza, błąd bazy, tryb edycji, sumy i filtrowanie listy, cofanie usunięcia, agregacja statystyk z limitem (fałszywe DAO) | ✔ |
| `AppUiTest` (3, Compose) | nawigacja dolnym paskiem, błędy walidacji pustego formularza, odrzucenie nieprawidłowej kwoty | ✔ |

## 10. Github
https://github.com/NodeNameA/MusaProject