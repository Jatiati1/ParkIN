ParkIN Desktop

A runnable JavaFX starter for the Texas Tech HCI parking project. Takes the Figma flow and turns it into a desktop window: a white Microsoft-style sign in screen, a full window pale campus map and a central bottom dock with permit selection, lot details and navigation.

Running the project opens up a separate desktop window. The terminal will display the build messages and application logs. It's a native Java app, no browser, no web server.

Run

Install a JDK 21 and Maven 3.9 or newer and ensure their bin directories are on your PATH. JavaFX dependencies are declared in pom.xml so you don't need a separate JavaFX SDK installation.

From the project directory on Windows:

.\run.cmd

Or run directly with Maven:

mvn javafx:run

Maven requires internet access the first time it resolves the dependencies and plugins. The application itself then runs completely offline. A successful first run means that mvn -o javafx:run will use the cached build dependencies.

For an IDE Run button:

* VS Code: install the Java Extension Pack, open this folder and let Java import the Maven project. Then select 'Run ParkIN Desktop' from Run and Debug. The configuration is in .vscode/launch.json.
* IntelliJ IDEA: open pom.xml as a Maven project, select JDK 21, let the dependencies resolve and then run edu.ttu.parkin.Launcher.main().

If the startup fails then check java -version and mvn -version. Maven must be using JDK 21. Just close the app window to end the run.

Try the prototype

1. Enter a TTU style email (e.g. some.user@ttu.edu) and select Next. The two account help links show local prototype guidance. No password is requested.
2. Open 'Select Your Permit' in the bottom dock and then choose 'Commuter North ePermit'. The eligible C1/C3/C4 areas will turn yellow. Their green or red badges will then indicate whether they're available.
3. Select C4 on the map. The dark bottom sheet shows 0 available / 180 occupied, a 30 day occupancy graph and the demo update time. Use the alternative lot action on it to open up an available lot for the same permit.
4. Close the details, go to Select Your Lot and search by lot name or nearby landmark. The results will be restricted to those within the selected permit. Select Change Permit in that panel to choose a different category.
5. Save a lot, then use the bookmark button for your Saved Lots. That list will contain all of your saved lots across all permit categories and has its own search function. The House button takes you back to Home.
6. Use Refresh in a lot sheet to advance the local simulation, the Information button for parking guidance and the top right profile icon → Sign out to return to sign-in.

Scroll over the map to zoom. Right click the map and select 'Reset map zoom' to return to the original view. Escape will close the lot details or take you back to the collapsed Home dock. The permit you have selected will remain when you navigate to other screens. Each screen will start off with a fresh search. Bookmarks will survive a restart.

The four Information tiles open the Permit Picker, Parking Rules, Events & Closures and the FAQs. The Permit Picker TTU link will open the official parking website in your browser. Parking guidance is in accordance with the University's published rules.

What is simulated

The red ParkIN logo, the muted map, the yellow eligibility areas, the dark detail sheet and the Home/bookmark/information dock all follow the supplied screens. The bottom sheet interaction is exactly as it is in the desktop version, the phone frame is not there. The campus map is a JavaFX map and is schematic rather than a geographic basemap.

Availability, capacities, eligibility, 30 day trends and walking times are all illustrative. The initial commuter fixtures are C1: 112 available / 180 total, C3: 143 / 180 and C4: 0 / 180. Refreshes will change the local values (C4 is deliberately kept full). The Microsoft style screen will only check the email format, it won't connect to Microsoft or a university account. There are no live maps, no parking sensors, no backend services and no guarantee of a parking space.

Saved lot IDs are written locally under .parkin/(one file per normalized demo email). The filenames use deterministic UUIDS (so it's not encryption or secure auth). The default is relative to the working directory. You can change it by setting the JVM property parkin.dataDir. For instance in VS Code you'd add "vmArgs": "-Dparkin.dataDir=C:/ParkINData" to your launch.json or the equivalent VM argument in Intellij. If you're just invoking java directly with the JavaFX runtime/classpath in place then you'd put -Dparkin.dataDir=... before the main class.

Checks and code map

Run service/model/storage tests with:

mvn test

The optional GUI smoke test requires an interactive desktop and writes screenshots to target/screenshots/:

mvn "-Dparkin.uiTest=true" test

The service suite checks the filtering, count/history invariants, email validation and bookmark persistence. The opt-in GUI suite walks through the sign-in and parking flow and captures the screens that it visits. Current test output can be viewed in target/surefire-reports/ and the screenshots in target/screenshots/.

See docs/CODE_MAP.md for the architecture, screen to file mapping and where to change the prototype data and behavior. The JavaFX/Maven setup is as per the official OpenJFX setup guide.
