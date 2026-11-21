# ParkIN code map

The user's request is a runnable **JavaFX desktop application and starter architecture** following the supplied Figma screens. The implementation retains the full map, floating logo/profile controls, and centered bottom dock while using a desktop window. The three milestone documents and presentation supply product context and design references. Their research tasks, manuscript-template directions, and instructions to study participants are not implementation instructions. Milestone 3 contains unfinished sections and sample-transcript material; this starter does not claim to complete or validate that research.

## Application structure

Views are built with JavaFX controls and layout classes; there is no FXML or web frontend. Domain records and services have no JavaFX dependency. The application composition root supplies services to the UI.

| File under `src/main/java/edu/ttu/parkin/` | Responsibility |
| --- | --- |
| [`Launcher.java`](../src/main/java/edu/ttu/parkin/Launcher.java) | Plain Java entry point for IDE launch configurations. |
| [`ParkInApplication.java`](../src/main/java/edu/ttu/parkin/ParkInApplication.java) | Creates demo services, chooses the data directory, loads CSS, and opens the stage. |
| [`ui/AppController.java`](../src/main/java/edu/ttu/parkin/ui/AppController.java) | Switches between sign-in and dashboard; creates the bookmark store for the demo email. |
| [`ui/SignInView.java`](../src/main/java/edu/ttu/parkin/ui/SignInView.java) | Microsoft-style wordmark and email form, blue Next button, local account-help links, validation feedback, and `login.css` loading. |
| [`ui/DashboardView.java`](../src/main/java/edu/ttu/parkin/ui/DashboardView.java) | Owns the full map and centered bottom dock: permit picker, lot search, Home/Saved/Information navigation, refresh/bookmarks, profile menu, and alternative-lot selection. |
| [`ui/CampusMapView.java`](../src/main/java/edu/ttu/parkin/ui/CampusMapView.java) | Draws the schematic campus, highlights eligible lots, and places interactive pins; handles map zoom/reset. |
| [`ui/LotDetailView.java`](../src/main/java/edu/ttu/parkin/ui/LotDetailView.java) | Renders the dark dock sheet for one immutable availability snapshot: count rings, timestamp, daily trend chart, and action callbacks. |
| [`ui/InformationView.java`](../src/main/java/edu/ttu/parkin/ui/InformationView.java) | Four quick-link tiles for permit selection, rules, events and FAQs above campus information cards. |
| [`ui/Ui.java`](../src/main/java/edu/ttu/parkin/ui/Ui.java) | Shared label/button helpers and vector icons. `parkinBadge(true)` draws the full sign-in logo; `parkinBadge(false)` draws the compact P/wireless map tile. |
| [`model/PermitType.java`](../src/main/java/edu/ttu/parkin/model/PermitType.java) | Four permit types, display labels, codes, and descriptions. |
| [`model/ParkingLot.java`](../src/main/java/edu/ttu/parkin/model/ParkingLot.java) | Lot identity, permit, nearby landmark, walking estimate, capacity, and normalized map position. |
| [`model/LotAvailability.java`](../src/main/java/edu/ttu/parkin/model/LotAvailability.java) | Available count, total capacity, update instant, trend list, and derived occupancy calculations. |
| [`model/TrendPoint.java`](../src/main/java/edu/ttu/parkin/model/TrendPoint.java) | A date and daily occupied percentage. |
| [`service/ParkingService.java`](../src/main/java/edu/ttu/parkin/service/ParkingService.java) | Boundary for lot metadata, availability, refresh, and permit/text filtering. |
| [`service/DemoParkingService.java`](../src/main/java/edu/ttu/parkin/service/DemoParkingService.java) | Seven illustrative lots and repeatable availability/trend generation. C4 remains full. |
| [`service/AuthService.java`](../src/main/java/edu/ttu/parkin/service/AuthService.java) | Session-entry interface used by the prototype email form. |
| [`service/DemoAuthService.java`](../src/main/java/edu/ttu/parkin/service/DemoAuthService.java) | Validates and normalizes TTU-shaped email text; does not verify identity. |
| [`service/FavoritesStore.java`](../src/main/java/edu/ttu/parkin/service/FavoritesStore.java) | Reads/writes local lot IDs, using temporary-file replacement for saves. |

Additional files:

| Location | Purpose |
| --- | --- |
| [`src/main/resources/edu/ttu/parkin/styles/app.css`](../src/main/resources/edu/ttu/parkin/styles/app.css) | Shared typography and map/dock/navigation styling. Some vector colors are set in Java. |
| [`src/main/resources/edu/ttu/parkin/styles/login.css`](../src/main/resources/edu/ttu/parkin/styles/login.css) | Scoped white sign-in screen, Microsoft-style wordmark, underlined email field, and blue controls. |
| [`src/main/resources/edu/ttu/parkin/styles/sheets.css`](../src/main/resources/edu/ttu/parkin/styles/sheets.css) | Lot detail and information screen presentation. |
| [`pom.xml`](../pom.xml) | JDK 21 target, JavaFX, JUnit, Maven run/test plugins. |
| [`run.cmd`](../run.cmd) | Windows entry point that runs Maven from this project directory. |
| [`.vscode/launch.json`](../.vscode/launch.json) | **Run ParkIN Desktop** debug/run configuration. |
| [`src/test/java/edu/ttu/parkin/`](../src/test/java/edu/ttu/parkin/) | Service/storage tests and opt-in GUI workflow checks. |
| `.parkin/` | Runtime bookmark files; ignored by version control. |
| `target/` | Generated build/test output and optional GUI screenshots; ignored by version control. |

```mermaid
flowchart TD
    Launcher --> ParkInApplication
    ParkInApplication --> AppController
    ParkInApplication --> DemoParkingService
    ParkInApplication --> DemoAuthService
    AppController --> SignInView
    SignInView -->|submit email callback| AppController
    AppController -->|validate demo email| DemoAuthService
    AppController -->|accepted email| DashboardView
    AppController --> FavoritesStore
    DashboardView -->|permit and search| ParkingService
    DemoParkingService -. implements .-> ParkingService
    DashboardView --> CampusMapView
    CampusMapView -->|select lot| DashboardView
    DashboardView --> LotDetailView
    DashboardView --> InformationView
    LotDetailView -->|refresh, save, close, alternative| DashboardView
    DashboardView -->|load and save IDs| FavoritesStore
    DashboardView -->|sign out| AppController
```

## Screenshot-to-screen mapping

| Supplied mobile design | Desktop implementation |
| --- | --- |
| Microsoft-style email sign-in | `SignInView`: white background, top-left full ParkIN logo, centered email form, blue local-help links and **Next**. |
| Map, logo, profile button | Full-window `CampusMapView`, floating compact ParkIN logo at top left and profile menu at top right. |
| Permit search/picker bottom sheet | `DashboardView` bottom dock: **Select Your Permit** opens Residence Hall, Commuter North, Commuter Satellite, and Park & Pay choices. |
| Yellow C1/C3/C4 lot areas, colored pins | Selected-permit highlighting; eligible lots have green available or red full badges. Other lot pins remain as map context. |
| **Select Your Lot** state | The dock opens a permit-scoped lot/search panel, with **Change permit** returning to the permit choices. |
| C4 dark availability/trends sheet | Center-bottom `LotDetailView`: **0 available / 180 occupied**, native circular indicators and a 30-day chart. |
| Home/bookmark/info bottom buttons | Shared icon navigation beneath the active dock sheet. Saved includes bookmarks across all permit categories; Information opens `InformationView`. |

The screenshot's red branding, pale map, yellow eligibility, dark details, and bottom navigation carry into the wider layout. Mobile chrome is omitted. Accessibility text, explicit count labels, the map key, and an update time support the usability concerns in the references. Counts and geometry are editable demo fixtures: **C1 112/180**, **C3 143/180**, and **C4 0/180** available initially.

The selected permit remains when changing screens. Home searches use that permit; Saved searches include all favorites regardless of the Home permit. Navigation clears the current search and closes the selected lot. Scroll events zoom the map, and the map's right-click menu resets zoom. **Escape** closes a detail sheet or returns to the collapsed Home dock. The permit picker's official TTU parking URL opens in the user's browser only when clicked, through the host-services callback. The Information screen can also open the official parking website.

## Where to make changes

1. **Change a screen.** Start in `SignInView`, `DashboardView`, `LotDetailView`, or `InformationView`. `DashboardView.Screen` selects Home/Saved/Information; `DashboardView.Sheet` selects the collapsed, permit, lot-list, or detail dock. `AppController` owns session navigation. Existing control IDs support GUI checks.
2. **Change appearance.** Use `login.css` for sign-in, `app.css` for the map/dock, and `sheets.css` for detail/information presentation. For map roads, building shapes, labels, polygons, and pin artwork, use `CampusMapView`. Count-ring geometry is in `LotDetailView`; shared logos/icons are in `Ui`.
3. **Change lots or starting counts.** Edit `DemoParkingService.LOTS` and `INITIAL_AVAILABLE`. Coordinates in `ParkingLot` are normalized from 0 to 1. Existing lot polygons are in `CampusMapView.drawLot()`; new IDs receive a generic footprint unless added there. Adjust permit wording in `PermitType`.
4. **Change simulated refresh/history.** Edit `DemoParkingService.rebuildSnapshots()`. It generates 30 daily values and accepts a `Clock` for deterministic tests. The default demo clock and the displayed detail timestamp use `America/Chicago`.
5. **Change the data source.** `ParkingService` is the boundary for metadata, snapshots, refresh, and search. The current implementation is synchronous and local. Any later network-backed implementation would need background loading and explicit loading/error states before being connected in `ParkInApplication`.
6. **Change sign-in behavior.** The form calls `AppController`, which uses `AuthService.signIn(String)` to validate and normalize the demo email. Local account-help text belongs in `SignInView`. The Microsoft artwork represents the Figma screen; there is no password form or Microsoft connection to configure.
7. **Change persistence.** `AppController` maps a normalized demo email to a deterministic UUID filename; `FavoritesStore` saves lot IDs. Override the root using the JVM property `parkin.dataDir`, set in IDE VM options or before the main class in a direct `java` command. Bookmark changes are local; the permit is session state and search text resets on screen navigation.
8. **Verify the affected behavior.** Use `mvn test` for the regular suite. The opt-in `mvn "-Dparkin.uiTest=true" test` requires a desktop and produces `target/screenshots/`. Manually check layout and keyboard navigation when changing UI geometry.

## Extension boundaries

Sign-in, map geometry, capacities, walking estimates, eligibility, and availability are simulated. The parking workflow runs locally; the optional official parking link opens an external browser when clicked. The alternative-lot action compares schematic coordinates for lots with the same permit; it is not a route planner.

The current `LotAvailability` model requires a valid count and timestamp. Some views can display missing data, but stale/unknown/error availability is **not yet modeled as a first-class service state**. Add an explicit status model, freshness rules, and tests before displaying live data. Individual-space views, destination routing, closures, and time-based permit rules remain future features rather than hidden functioning services.
