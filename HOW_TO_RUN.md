# ▶️ How to Run

[← Back to README](README.md)

All run modes in one place. Replace `<your-db-password>` with your own; never commit it.

**Contents:** [TestNG + Extent](#-1-testng--extent-report) · [Cucumber + Allure](#-2-cucumber--allure-report) · [Selenium Grid](#-3-selenium-grid-testng) · [Docker](#-4-docker--selenium-grid-testng) · [GitHub Actions](#%EF%B8%8F-5-cloud-github-actions-testng--cucumber) · [Jenkins](#%EF%B8%8F-6-jenkins-cucumber) · [Settings](#-7-settings)

---

### 🧪 1. TestNG + Extent report

One suite file per browser. `-DsuiteXmlFile` is required.

```bash
# Chrome
mvn clean test -DsuiteXmlFile=testng-chrome.xml -Dbrowser=chrome -DrunOnGrid=false -DdbPassword=<your-db-password>

# Firefox
mvn clean test -DsuiteXmlFile=testng-firefox.xml -Dbrowser=firefox -DrunOnGrid=false -DdbPassword=<your-db-password>

# Edge
mvn clean test -DsuiteXmlFile=testng-edge.xml -Dbrowser=edge -DrunOnGrid=false -DdbPassword=<your-db-password>
```

Report: `test-output/testng-chrome.html` (or `testng-firefox.html` / `testng-edge.html`). The dashboard shows the **State summary** table: each failure label, pass, fail, skipped and time taken per state.

What a failed county shows:

| Failure | Proof in the report |
|---|---|
| Broken Link, Website Down, SSL Error, Timeout, Server Error | Response details: link, redirect, status or error, response time, tries, time of the check |
| Bots Blocked, Client Error, Assertion Fail | Screenshot of a second check in the browser, titled for example "Opened in browser" or "Blocked in browser too" |
| Website link absent | Message only: NACO has no link for this county |

> To run fewer states, comment out `<test>` blocks in the suite file, or change the `stateList` parameter of a TC4 test (for example `'CO'` → `'CO','UT'`).

---

### 🥒 2. Cucumber + Allure report

Cucumber opens a **local browser** and uses the `cucumber` Maven profile, so TestNG classes are not picked up.

Set the DB password once per terminal:
```bash
export DB_PASSWORD=<your-db-password>
```
Windows (Command Prompt): `set DB_PASSWORD=<your-db-password>`

**One runner:**
```bash
mvn clean test -Pcucumber -Dtest=RunnerKansas
```

**Several runners in one build** (up to 3 run at the same time, each in its own Java process with its own browser; change `forkCount` in the `cucumber` profile of `pom.xml`):
```bash
mvn clean test -Pcucumber -Dtest=RunnerKansas,RunnerNorthDakota,RunnerPennsylvania,RunnerMichigan
```

**Another browser:**
```bash
mvn clean test -Pcucumber -Dtest=RunnerIndiana -Dbrowser=firefox
```

**Check the feature files without opening a browser (dry run):**
```bash
mvn test -Pcucumber -Dtest=RunnerKansas -Dcucumber.execution.dry-run=true
```

Runners: `RunnerIndiana` · `RunnerMichigan` · `RunnerKansas` · `RunnerNorthDakota` · `RunnerPennsylvania` · `RunnerTexas` · `RunnerWithLessCountyStates` (SD, ID, AK, SC, OK).

**From Eclipse / IntelliJ:** right-click a runner class → **Run As → JUnit Test**. Add `DB_PASSWORD` in the run configuration's Environment tab.

**View the report:**
```bash
allure serve allure-results
```
Every county is its own result. The **Categories** tab groups the failures by label, and a failed county shows the same proof as in the TestNG report (table in section 1): response details, or a browser screenshot with its title.

> ⚠️ `mvn clean` does not delete `allure-results/`. Delete it before a new run if you don't want old results mixed in.

**Add a new state:**
1. Copy an existing feature file to `src/test/resources/naco/CucumberFeature/<Region>/County_XX.feature`, change the state code, and list the county names under `Examples`.
2. Copy a runner (for example `RunnerKansas`) to `RunnerXxx` and point `features` at the new file.
3. Make sure the state code is in the `USA` table.

---

### 🌐 3. Selenium Grid (TestNG)

**Standalone** (use a server jar that matches Selenium 4.43):
```bash
java -jar selenium-server-<version>.jar standalone
mvn clean test -DsuiteXmlFile=testng-chrome.xml -Dbrowser=chrome -DrunOnGrid=true -DhubUrl=http://localhost:4444/wd/hub -DdbPassword=<your-db-password>
```

**Hub + nodes:**
```bash
java -jar selenium-server-<version>.jar hub
java -jar selenium-server-<version>.jar node --hub http://<hub-ip>:4444 --port 5555 --driver-implementation chrome  --max-sessions 2
java -jar selenium-server-<version>.jar node --hub http://<hub-ip>:4444 --port 5556 --driver-implementation firefox --max-sessions 2
java -jar selenium-server-<version>.jar node --hub http://<hub-ip>:4444 --port 5557 --driver-implementation MicrosoftEdge --max-sessions 2

mvn clean test -DsuiteXmlFile=testng-firefox.xml -Dbrowser=firefox -DrunOnGrid=true -DhubUrl=http://<hub-ip>:4444/wd/hub -DdbPassword=<your-db-password>
```
Open <http://localhost:4444/ui/> to watch the sessions.

---

### 🐳 4. Docker + Selenium Grid (TestNG)

```bash
docker compose up -d selenium-hub chrome
docker compose run --rm -e DOCKER_MAVEN_ARGS="-DsuiteXmlFile=testng-chrome.xml -Dbrowser=chrome -DdbPassword=<your-db-password>" test-runner
docker compose down
```
💡 The compose file has a Chrome node only. For Firefox or Edge, add a `selenium/node-firefox` or `selenium/node-edge` service the same way (with `shm_size: 2gb`).
💡 Inside the container `localhost` is the container itself. To reach MySQL on your machine, add `-DdbUrl=jdbc:mysql://host.docker.internal:3306/naco`.
💡 Watch the browser live at <http://localhost:7900> (VNC, no password).

---

### ☁️ 5. Cloud: GitHub Actions (TestNG + Cucumber)

Nothing to run by hand. Every `git push` to `main` (or **Run workflow** in the Actions tab) starts `.github/workflows/selenium-grid.yml`.

17 VMs run at the same time: 10 for TestNG and 7 for Cucumber. A last job makes one report from all of them.

**TestNG: ten VMs.** Each VM runs one suite file:

| VM | Suite file | Tests |
|---|---|---|
| chrome-1 | `testng-chrome-1.xml` | SouthAtlantic_json, Louisiana |
| chrome-2 | `testng-chrome-2.xml` | MidWest_DB, Colorado |
| chrome-3 | `testng-chrome-3.xml` | Northeast_excel, MiddleAtlantic_excel |
| chrome-4 | `testng-chrome-4.xml` | Georgia, Nebraska |
| firefox-1 | `testng-firefox-1.xml` | West_excel |
| firefox-2 | `testng-firefox-2.xml` | MidWest_DB, Montana |
| firefox-3 | `testng-firefox-3.xml` | South_json, Minnesota |
| edge-1 | `testng-edge-1.xml` | Illinois, Nevada + Kentucky |
| edge-2 | `testng-edge-2.xml` | Iowa, Arkansas |
| edge-3 | `testng-edge-3.xml` | Missouri, Virginia |

Every TestNG VM:

1. starts MySQL 8 and inserts the state codes of `.github/usa-states.sql` into `USA`,
2. starts a Selenium Grid (`.github/docker-compose-grid.yml`): hub + 2 browser nodes + 2 video recorders,
3. waits for its turn (10 seconds between the VMs, so that they do not all open NACO at once) and runs its suite,
4. uploads `video-<vm>` (one mp4 per test, kept 14 days) and its JSON results for the merge job.

**Cucumber: seven VMs.** Each VM runs one runner: `RunnerTexas`, `RunnerKansas`, `RunnerIndiana`, `RunnerMichigan`, `RunnerPennsylvania`, `RunnerNorthDakota` and `RunnerWithLessCountyStates` (SD, ID, AK, SC, OK). It starts MySQL the same way, runs Chrome on the VM itself with a virtual screen (`xvfb`), and uploads its Allure results. There is no Grid and no video.

**Last job: combined Allure report.** `ReportMerger` turns the TestNG JSON files into Allure results and gives the Cucumber results the same groups. Allure makes the only report from them, `allure-report`. The uploads of the single VMs are then deleted (they stay for one day if a VM failed). Download the report (open the run → **Artifacts**), **unzip it**, and open `allure-report.html`. The screenshots are inside the page, so the one HTML file is all you need.

| Tab | Shows |
|---|---|
| Overview | Pass rate, and under **Environment** (click **Show all**) one line per state: pass, each failure label, time taken. **VMs** shows for example "16 of 17" if a VM delivered no results |
| Categories | Failure label → state → counties |
| Suites | State → counties, passed and failed |
| Behaviors | Browser → VM → counties |
| Timeline | When each VM ran which state |

To make the same report on your own machine, put the TestNG JSON files (`testng-….json`) and the Cucumber `allure-results` folders into one folder (needs the Allure command line; GitHub uses 2.40.0):
```bash
mvn -q clean compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=naco.reusablecomponent.ReportMerger" "-Dexec.args=<folder with the results> target/allure-results"
allure generate target/allure-results --single-file -o target/allure-report
```

> The full suites (`testng-chrome.xml`, …) are still used for local, Grid and Docker runs, which make an Extent report. If you add or change a test there, change the matching `testng-<browser>-<n>.xml` too.
> To add a VM, add a suite file or a runner and its line under `matrix`, and raise the `17` in the merge step. A new state also needs a line in `.github/usa-states.sql`.

```bash
git add .
git commit -m "your message"
git push
```
If the push is rejected because GitHub has newer commits: `git pull --rebase origin main`, then `git push`.

Required repository secret: `MYSQL_ROOT_PASSWORD` (Settings → Secrets and variables → Actions).

---

### 🛠️ 6. Jenkins (Cucumber)

The `Jenkinsfile` in the project root runs the Cucumber runners only. It uses `bat`, so the Jenkins agent is Windows.

**One-time setup**

1. Install Jenkins and open <http://localhost:8080>.
2. **Plugins** (Manage Jenkins → Plugins): Pipeline, Git, JUnit, Allure, Timestamper.
3. **Tools** (Manage Jenkins → Tools):
   - JDK 17
   - Maven installation named **`Maven3`**
   - Allure Commandline with the same name the `Jenkinsfile` uses in `allure commandline: '…'`
4. **Credential** (Manage Jenkins → Credentials → System → Global → Add):
   - Kind: **Secret text**
   - Secret: your MySQL password
   - ID: **`naco-db-password`**
5. **Job:** New Item → **Pipeline** → Pipeline script from SCM → Git → `https://github.com/KA0625/selenium-restapi-qa-framework.git`, branch `*/main`, script path `Jenkinsfile`.

The Jenkins machine needs MySQL reachable at `localhost:3306` (or set `DB_URL`) and Chrome installed, because Cucumber opens a local browser.

**Run**

1. Open the job → **Build with Parameters**.
2. Choose `RUNNER`: `RunnerKansas`, `RunnerNorthDakota`, `RunnerPennsylvania`, `RunnerMichigan`, `RunnerIndiana`, `RunnerTexas`, `RunnerWithLessCountyStates`, or `ALL` (the six state runners).
3. Click **Build**.

The pipeline runs:
```bash
mvn -B clean test -Pcucumber -Dtest=<RUNNER> -Dbrowser=chrome -DrunOnGrid=false
```

**Results:** on the build page, **Test Result** (JUnit, one line per county) and **Allure Report**.

> Jenkins builds what is on GitHub, so push your changes before you build.

---

### 🔧 7. Settings

Each setting is read in this order: **environment variable → `-D` property → `global.properties`**.

| Setting | `-D` property | Env variable | Default |
|---|---|---|---|
| Browser | `-Dbrowser` | `BROWSER` | `chrome` |
| Run on Grid (TestNG only) | `-DrunOnGrid` | `RUN_ON_GRID` | `true` |
| Grid URL (TestNG only) | `-DhubUrl` | `SELENIUM_HUB_URL` | `http://localhost:4444/wd/hub` |
| Chrome version (TestNG only) | `-DbrowserVersion` | `BROWSER_VERSION` | latest |
| Base URL | `-DbaseUrl` | `BASE_URL` | `https://explorer.naco.org` |
| DB URL | `-DdbUrl` | `DB_URL` | `jdbc:mysql://localhost:3306/naco` |
| DB user | `-DdbUser` | `DB_USER` | `root` |
| DB password (required) | `-DdbPassword` | `DB_PASSWORD` | none |

> `mvn test` without `-DsuiteXmlFile` or `-Pcucumber` stops with `testSuiteXmlFiles0 has null value`.
