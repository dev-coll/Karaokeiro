# Karaoke Songbook (Android)

Browse the karaoke catalog, keep favorites, and manage a wish list of songs to sing.

## Stack
Kotlin · Jetpack Compose (Material 3) · Room (with FTS4 search) · AGP 9 · Gradle 9 · minSdk 26 · compile/target SDK 37

## Modules
| Module | What it is |
|---|---|
| `:csv` | Pure Kotlin CSV parser and validator for the song catalog. Shared by the app and the build check. |
| `:app` | The Android app. |

## Song catalog: `app/src/main/assets/songs.csv`
The first line must be exactly:
```
number,name,author,beginning
```
- `number`: required, whole number, unique (karaoke number)
- `name`: required
- `author`, `beginning`: optional
- UTF-8 (BOM allowed), comma separated, quote fields that contain commas: `"Hello, Goodbye"`

**The build fails if the file breaks these rules**, and lists the bad lines. Check it on its own with:
```
./gradlew :app:validateSongsCsv
```

When an app update ships a changed CSV, the app reloads it on next launch. Songs are matched by
`number`, so favorites and wish list items are kept. Songs whose number was removed from the CSV
are deleted together with their favorites and wish items, so avoid removing numbers.

## Build & test
```
./gradlew assembleDebug     # APK in app/build/outputs/apk/debug/
./gradlew test              # CSV parser + database/search tests (Robolectric, no device needed)
```

## Code map
- `data/db/` – Room entities (`Song`, `SongFts`, `Favorite`, `WishItem`, `CatalogMeta`), DAOs, database
- `data/catalog/CatalogLoader.kt` – loads/reloads the bundled CSV
- `data/Repositories.kt` – songs (search), favorites, wish list
- `ui/` – Compose screens (Songs list done; Favorites and Wish list are placeholders)

## Continuous integration
`.github/workflows/ci.yml` runs on every pull request and on pushes to `main`: it builds the debug APK
(which also checks `songs.csv`) and runs all unit tests. A debug APK is attached to each successful run
for 7 days. Test reports are attached when a run fails.
