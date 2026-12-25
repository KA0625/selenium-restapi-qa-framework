<div align="center">

# 🎯 Selenium + REST API QA Automation Framework

### Portfolio project by Aathirai Sethuraman · UI, API, BDD and CI/CD test automation in Java

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Selenium](https://img.shields.io/badge/Selenium-4.43-43B02A?logo=selenium&logoColor=white)
![TestNG](https://img.shields.io/badge/TestNG-7.12-FF6F00)
![Cucumber](https://img.shields.io/badge/Cucumber-7.15-23D96C?logo=cucumber&logoColor=white)
![REST Assured](https://img.shields.io/badge/REST%20Assured-5.4-6DB33F)
![Docker](https://img.shields.io/badge/Docker-Selenium%20Grid-2496ED?logo=docker&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)
![Jenkins](https://img.shields.io/badge/CI-Jenkins-D24939?logo=jenkins&logoColor=white)

</div>

## 🌟 Overview

This framework validates the **NACO County Explorer** (<https://explorer.naco.org>): for every US state it reads the list of counties, gets each county's website link from the NACO API, and verifies that the link is alive (HTTP 200). That is roughly **3,000 county websites** checked across 50 states.

It combines **UI automation** (Selenium), **API / link validation** (REST Assured), **data-driven testing**, **BDD**, **parallel and distributed execution**, and **CI/CD**, all on top of a single shared Page Object and REST API core.

## 📸 Results at a glance

**TestNG → Extent Report**

![Extent dashboard with passed and failed tests and the timeline](docs/images/extent-dashboard.png)

*Failure labels, and the summary table with the time taken per state (Edge suite):*

![Extent failure labels and state summary table](docs/images/extent-state-summary.png)

*State summary from the Firefox suite:*

![Extent state summary table for the Firefox suite](docs/images/extent-state-summary-firefox.png)

**Cucumber → Allure Report**

![Allure overview of the Indiana run](docs/images/allure-overview.png)

*Each failure shows its label, website and status code:*

![Allure list of labelled failures](docs/images/allure-failures.png)

## 🎬 Demo videos

- [TestNG parallel run + Extent report](https://youtu.be/w9bJIOvSb-0)
- [Cucumber run + Allure report](https://youtu.be/gN-vjj1KcRU)
- [Docker + Selenium Grid run](https://youtu.be/1LFiWLF-zBs)

## 🎨 Why this project is intentionally multi-approach

Designed as a reference architecture to implement and compare multiple test designs, data sources, and execution environments on top of a single shared Page Object core. Here, I also tried nested data-driving: the first level comes from MySQL, Excel, or JSON, and the second level collects the counties of each state and data-drives link validation through REST API.
This style of data-driving is commonly avoided in real-time projects due to heavy load and fluctuating results, yet I gave it a try since this is a portfolio project—and it worked out. Because the framework includes the core structure, data-driven methods, and execution timing, it can also serve as a core layer for pivot testing in other projects. 

| Dimension | Typical project | What this project demonstrates |
|---|---|---|
| 🧪 Test framework | TestNG **or** Cucumber | **TestNG** and **Cucumber (BDD)** |
| 🗂️ Data-driven source | Usually MySQL | **Excel · JSON · MySQL (JDBC) · suite-XML parameters** |
| 🔗 Link check | REST API | **REST Assured**, in its own `naco.api` package |
| 📊 Report | Extent or Allure | **Extent** (TestNG, local runs) and **Allure** (Cucumber, and everything on GitHub Actions) |
| 🖥️ Execution | Local first, then cloud | **Local · Selenium Grid (standalone / hub + nodes) · Docker · ☁️ Cloud · Jenkins** |
| 🌐 Browsers | Multiple browsers | **Chrome · Firefox · Edge** |
| 🚀 CI/CD | GitHub Actions | **GitHub Actions** (on every push: TestNG on 10 VMs with Docker + Selenium Grid and Cucumber on 7 VMs, all in parallel) and **Jenkins** (one Cucumber runner at a time) |

> Each approach runs on its own and has its own report, while all of them share one Page Object and REST API core.

## 🏛️ Architecture

Four layers, based on the ISTQB Generic Test Automation Architecture (gTAA). Both test tracks share the same page objects and REST client.

```mermaid
block-beta
  columns 4
  LB1["LAYER 1<br/>TEST SCRIPTS"]
  block:B1:3
    columns 2
    T1["🧪 TestNG → Extent (local) / Allure (cloud)<br/>TC1 – TC10 · CountyWebsiteCheck<br/>Chrome, Firefox and Edge suites"]
    T2["🥒 Cucumber → Allure Report<br/>Features · Step definitions · Hooks<br/>One runner per state"]
  end
  LB2["LAYER 2<br/>BUSINESS LOGIC"]
  block:B2:3
    columns 3
    P1["Page1WelcomePage<br/>open County Explorer"]
    P2["Page2CountyExpolorerPage<br/>select state · read counties"]
    P3["RestApiCounty<br/>NACO lookup · website status"]
  end
  LB3["LAYER 3<br/>CORE LIBRARY"]
  block:B3:3
    columns 4
    C1["Driver & Config<br/>BaseTest<br/>ConfigReader"]
    C2["Data Readers<br/>Excel · JSON<br/>Database"]
    C3["Reporting<br/>Listeners<br/>Failure labels"]
    C4["Resilience<br/>Retry · Waits<br/>Screenshots"]
  end
  LB4["LAYER 4<br/>ADAPTERS"]
  block:B4:3
    columns 4
    A1["Selenium<br/>WebDriver"]
    A2["REST Assured"]
    A3["JDBC · MySQL"]
    A4["Apache POI<br/>Jackson"]
  end
  LB5["EXECUTION"]
  ENV["Local · Selenium Grid · Docker · GitHub Actions · Jenkins"]:3
  LB6["TARGET"]
  SUT["🎯 explorer.naco.org + NACO API + county websites"]:3
  style LB1 fill:#7c3aed,color:#fff,stroke:#7c3aed
  style LB2 fill:#0ea5e9,color:#fff,stroke:#0ea5e9
  style LB3 fill:#10b981,color:#fff,stroke:#10b981
  style LB4 fill:#f59e0b,color:#fff,stroke:#f59e0b
  style LB5 fill:#0f172a,color:#fff
  style LB6 fill:#4f46e5,color:#fff
  style ENV fill:#0f172a,color:#fff
  style SUT fill:#4f46e5,color:#fff
  style B1 fill:#f5f3ff,stroke:#7c3aed
  style B2 fill:#eff6ff,stroke:#0ea5e9
  style B3 fill:#ecfdf5,stroke:#10b981
  style B4 fill:#fff7ed,stroke:#f59e0b
```

### How a county is checked

```mermaid
flowchart LR
    A[States<br/>MySQL / Excel / JSON / XML param] --> B[Page Objects<br/>select state · read counties]
    B --> C[RestApiCounty<br/>NACO county lookup]
    C -->|not found / no answer| X1[NACO Integration Error]
    C -->|found| D{Website link<br/>in NACO data?}
    D -->|empty| X2[Website Link Absent]
    D -->|yes| E[REST Assured GET<br/>follow redirects<br/>retry once on error]
    E -->|200| P[✅ Pass]
    E -->|other status / error| X3[Labelled failure<br/>Down · Timeout · SSL · Bots Blocked · Broken Link · 4xx · 5xx]
    X3 -->|Down · Timeout · SSL · Broken Link · 5xx| S[Response details<br/>link · status or error · time · tries]
    X3 -->|Bots Blocked · 4xx · Assertion Fail| S2[Second check in a real browser<br/>with a screenshot]
    P & X1 & X2 & S & S2 --> R[Extent / Allure report]
```

## 🛠️ Tech stack

| Area | Technology |
|---|---|
| Language / build | Java 17, Maven (default = TestNG, `cucumber` profile = Cucumber) |
| UI automation | Selenium WebDriver 4.43, WebDriverManager 5.7 |
| Test frameworks | TestNG 7.12, Cucumber 7.15 (JUnit 4 runner, PicoContainer) |
| API / link check | REST Assured 5.4 |
| Data | Apache POI (Excel), Jackson (JSON), MySQL Connector/J (JDBC) |
| Reporting | Extent Reports 5.1, Allure 2.24 |
| Infrastructure | Selenium Grid 4.43, Docker and Docker Compose |
| CI/CD | GitHub Actions, Jenkins (declarative pipeline) |

## 📁 Project structure

```
├── src/main/java/naco/
│   ├── api/                    # REST client
│   ├── pageobject/             # Page objects
│   └── reusablecomponent/      # Driver, config, reports, listeners
├── src/test/java/
│   ├── naco/testcases/         # TestNG tests
│   ├── naco/datadriven/        # Excel, JSON and database readers
│   ├── naco/StepDefinitionLatest/ and naco/hooks/   # Cucumber
│   └── runner/naco/            # Cucumber runners
├── src/test/resources/         # Feature files, JSON data, default settings
├── testng-chrome.xml, testng-firefox.xml, testng-edge.xml      # Full suites (local, Grid, Docker)
├── testng-<browser>-<n>.xml                                    # The same tests split for the 8 GitHub Actions VMs
├── Dockerfile, docker-compose.yml
├── docs/images/                # Report screenshots
├── .github/workflows/          # GitHub Actions
└── Jenkinsfile
```

## ▶️ How to run

You need JDK 17+, Maven 3.9+, a browser, and MySQL with a `naco` schema and a `USA (StateCode, StateName)` table.

**TestNG**
```bash
mvn clean test -DsuiteXmlFile=testng-chrome.xml -Dbrowser=chrome -DrunOnGrid=false -DdbPassword=<your-db-password>
```

**Cucumber**
```bash
mvn clean test -Pcucumber -Dtest=RunnerKansas -DdbPassword=<your-db-password>
```

The `cucumber` Maven profile runs only the Cucumber runners, so TestNG tests are not picked up.

📖 Other browsers, Grid, Docker, GitHub Actions, Jenkins and all settings: **[HOW_TO_RUN.md](HOW_TO_RUN.md)**

## 📊 Reports

| Track | Where | What you get |
|---|---|---|
| TestNG | `test-output/testng-chrome.html` (named after the suite) | Results, failure labels, response details or a browser screenshot, and a **summary table with the time taken per state** |
| TestNG (JSON) | `test-output/testng-chrome.json` | The same results as data; used to combine several runs into one report |
| GitHub Actions | `allure-report` artifact | One Allure report for all 17 VMs (TestNG and Cucumber), grouped by failure label, state and browser, plus a video per TestNG test in the `video-*` artifacts |
| Cucumber | `allure serve allure-results` | One result per county, grouped by failure label, with response details or a browser screenshot |

## 🔄 CI/CD

**GitHub Actions** splits the tests over **17 VMs that run at the same time** on every push to `main`: 10 for TestNG and 7 for Cucumber (one per runner). A last job combines all results into one Allure report.

```mermaid
flowchart LR
    P[git push to main] --> C1[VM chrome-1] & C2[VM chrome-2] & C3[VM chrome-3] & C4[VM chrome-4] & F1[VM firefox-1] & F2[VM firefox-2] & F3[VM firefox-3] & E1[VM edge-1] & E2[VM edge-2] & E3[VM edge-3]
    C1 & C2 & C3 & C4 & F1 & F2 & F3 & E1 & E2 & E3 -->|JSON with screenshots| M[Last job<br/>ReportMerger]
    P --> CU[7 Cucumber VMs<br/>TX · KS · IN · MI · PA · ND · SD+ID+AK+SC+OK]
    CU -->|Allure results| M
    M --> R[allure-report<br/>one report for all browsers]
    C1 & C2 & C3 & C4 & F1 & F2 & F3 & E1 & E2 & E3 -->|mp4| V[one video per test]
```

Each TestNG VM has its own MySQL 8 and its own Docker Selenium Grid (hub + 2 browser nodes + 2 video recorders), and runs at most 2 tests. Each Cucumber VM has its own MySQL 8 and runs Chrome directly.

**Jenkins** runs the Cucumber runner you choose.

```mermaid
flowchart LR
    U[Build with Parameters<br/>RUNNER = KS · ND · PA · MI · IN · TX · Latest · ALL] --> C[Checkout from GitHub]
    C --> X[Clean old allure-results]
    X --> M[mvn clean test -Pcucumber -Dtest=Runner…<br/>-Dbrowser=chrome -DrunOnGrid=false]
    S[(Jenkins credential<br/>naco-db-password)] -->|DB_PASSWORD| M
    M --> J[JUnit test results]
    M --> A[Allure report]
```

## 💡 What I learned

- **Execution speed:** A state's run time depends less on its number of counties than on how its websites behave. Slow sites, timeouts, retries and browser checks are what slow a run down.
- **How different frameworks work:** TestNG runs states and counties in parallel through suite XML files and data providers. Cucumber describes the same check in plain language and runs the scenarios of a state one at a time, sharing one browser through hooks. Up to 3 runners run in parallel, each in its own Java process, so no `ThreadLocal` is needed.
- **Handling 3xx redirects:** Many links redirect before they reach the real site. I follow each redirect myself, support relative and absolute addresses, and stop after 10 hops so that a redirect loop cannot hang the test.
- **Link health checks (HTTP and HTTPS):** A status code alone is not enough. DNS failures, timeouts and SSL errors return no status code at all, so I catch each one and give it its own label. Connection and read timeouts, plus one retry, keep the check reliable.
- **Parallel browsers and capacity:** More threads do not always mean faster runs. Matching the thread count to the available Grid browsers, and giving each browser container enough shared memory (2 GB here), helps prevent failures caused by the test setup rather than the website.
- **Two frameworks in one Maven project:** TestNG and Cucumber can share one `pom.xml`. A separate Maven profile with its own Surefire provider keeps each run from picking up the other's tests.
- **Useful failure reports:** Labels such as *Bots Blocked*, *Timeout* and *Broken Link* show whether a failure is a real website problem or a site refusing automated requests. A clear failure shows the response details; an unclear one is opened in a real browser, and the screenshot title says whether it opened there.
- **Clean design and security:** Keeping page objects and the REST client free of test logic lets both frameworks reuse them. Passwords stay out of the code and come from environment variables or Jenkins credentials.

## 👤 Author

**KA0625** · [GitHub](https://github.com/KA0625) · [LinkedIn](https://www.linkedin.com/in/aathirai-sethuraman/)
