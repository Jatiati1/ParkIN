# ParkIN Desktop

A runnable JavaFX starter for the Texas Tech HCI parking project. It carries the supplied Figma flow into a desktop window: a white Microsoft-style sign-in screen, a full-window pale campus map, and a centered bottom dock for permit selection, lot details, and navigation.

Running the project opens a **separate desktop window**. The terminal shows build messages and application logs. This is a native Java application, with no browser or web server.

## Run

Install a **JDK 21** and **Maven 3.9 or newer**, and make their `bin` directories available on `PATH`. JavaFX dependencies are declared in `pom.xml`; a separate JavaFX SDK installation is unnecessary.

From the project directory on Windows:

```powershell
.\run.cmd
```

Or run directly with Maven:

```powershell
mvn javafx:run
```

Maven needs internet access the first time it resolves dependencies and plugins. The application itself runs offline. After a successful first run, `mvn -o javafx:run` uses the cached build dependencies.

For an IDE Run button:

- **VS Code:** install Extension Pack for Java, open this folder, let Java import the Maven project, then select **Run ParkIN Desktop** in Run and Debug. The configuration is in `.vscode/launch.json`.
- **IntelliJ IDEA:** open `pom.xml` as a Maven project, select JDK 21, let dependencies resolve, and run `edu.ttu.parkin.Launcher.main()`.

If startup fails, check `java -version` and `mvn -version`; Maven must also be using JDK 21. Close the application window to end the run.

## Try the prototype

1. Enter a TTU-style email such as `some.user@ttu.edu` and select **Next**. The two account-help links display local prototype guidance. No password is requested.
2. Open **Select Your Permit** in the bottom dock, then choose **Commuter North ePermit**. Eligible C1/C3/C4 areas turn yellow; their green or red badges separately indicate availability.
3. Select **C4** on the map. Its dark bottom sheet shows **0 available / 180 occupied**, a 30-day occupancy chart, and the demo update time. Use its alternative-lot action to open an available lot for the same permit.
4. Close the details, open **Select Your Lot**, and search by lot name or nearby landmark. Results stay within the selected permit. Select **Change permit** in that panel to choose another category.
5. Save a lot, then use the bookmark button for **Saved lots**. This list includes all of your saved lots, across permit categories, and supports its own search. The house button returns to **Home**.
6. Use **Refresh** in a lot sheet to advance the local simulation, the **Information** button for parking guidance, and the top-right profile icon → **Sign out** to return to sign-in.

Scroll over the map to zoom. Right-click the map and choose **Reset map zoom** to restore the initial view. **Escape** closes lot details or returns to the collapsed Home dock. The chosen permit remains while switching screens; each new screen starts with a cleared search. Bookmarks survive restarts.

The four Information tiles open the permit picker, Parking Rules, Events & Closures, and FAQs. The permit picker's TTU link opens the official parking website in your browser. Parking guidance follows the university's [published rules](https://www.depts.ttu.edu/parking/Resources/RulesandRegulations/).

## What is simulated

The red ParkIN logo, muted map, yellow eligibility areas, dark detail sheet, and Home/bookmark/information dock follow the supplied screens. The bottom-sheet interaction remains in the desktop version; the phone frame is omitted. The campus map is drawn in JavaFX and is **schematic**, not a geographic basemap.

Availability, capacities, eligibility, 30-day trends, and walking times are illustrative. Initial commuter fixtures are **C1: 112 available / 180 total**, **C3: 143 / 180**, and **C4: 0 / 180**. Refresh changes local values; C4 deliberately stays full. The Microsoft-style screen checks email format only; it does not connect to Microsoft or a university account. There are no live maps, parking sensors, backend services, or guaranteed parking spaces.

Saved lot IDs are written locally under `.parkin/`, with a separate file for each normalized demo email. Filenames use deterministic UUID identifiers; this separation is not encryption or secure authentication. The default folder is relative to the working directory. To change it, set the JVM property `parkin.dataDir`, for example by adding `"vmArgs": "-Dparkin.dataDir=C:/ParkINData"` to the VS Code launch configuration or the equivalent VM option in IntelliJ. For a direct `java` invocation with the JavaFX runtime/classpath configured, place `-Dparkin.dataDir=...` before the main class.

## Checks and code map

Run service/model/storage tests with:

```powershell
mvn test
```

The optional GUI smoke test requires an interactive desktop and writes screenshots to `target/screenshots/`:

```powershell
mvn "-Dparkin.uiTest=true" test
```

The service suite checks filtering, count/history invariants, email validation, and bookmark persistence. The opt-in GUI suite exercises the sign-in and parking workflow and captures the screens it visits. Review current test output in `target/surefire-reports/` and screenshots in `target/screenshots/` after running the checks.

See [docs/CODE_MAP.md](docs/CODE_MAP.md) for the architecture, screen-to-file mapping, and the places to change the prototype's data and behavior. JavaFX/Maven setup follows the [official OpenJFX guide](https://openjfx.io/openjfx-docs/).
