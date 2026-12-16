<div align="center">

# 🎯 Selenium + REST API QA Automation Framework

### Multi-approach UI & API test automation framework built on a shared Page Object core

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Selenium](https://img.shields.io/badge/Selenium-4.43-43B02A?logo=selenium&logoColor=white)
![TestNG](https://img.shields.io/badge/TestNG-7.12-FF6F00)
![Cucumber](https://img.shields.io/badge/Cucumber-BDD-23D96C?logo=cucumber&logoColor=white)
![REST Assured](https://img.shields.io/badge/REST%20Assured-5.4-6DB33F)
![CDP](https://img.shields.io/badge/Chrome-DevTools%20Protocol-4285F4?logo=googlechrome&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![Selenium Grid](https://img.shields.io/badge/Selenium-Grid-FF9900)
![GitHub Actions](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)
![Extent](https://img.shields.io/badge/Report-Extent-E91E63)
![Allure](https://img.shields.io/badge/Report-Allure-8E44AD)

</div>

---

## 📋 Table of Contents
[Overview](#-overview) · [Why it looks "over-engineered"](#-why-this-project-is-intentionally-multi-approach) · [Architecture](#-architecture) · [Approaches at a glance](#-approaches-at-a-glance) · [Tech stack](#-tech-stack) · [Project structure](#-project-structure) · [Getting started](#-getting-started) · [Configuration](#-configuration) · [How to run](docs/HOW_TO_RUN.md) · [Reports](#-reports) · [CI/CD](#-cicd) · [Demo videos](#-demo-videos) · [Known notes](#-known-notes) · [Author](#-author)

---

## 🌟 Overview

This framework validates the **NACO County Explorer** (<https://explorer.naco.org>): for every US state it reads the list of counties, opens each county's website, and verifies that the link is alive (HTTP 200). That is roughly **3,000 county websites** checked across 50 states.

It combines **UI automation** (Selenium), **API / link validation** (REST Assured and Chrome DevTools Protocol), **data-driven testing**, **BDD**, **parallel and distributed execution**, and **CI/CD**, all on top of a single shared Page Object core.

---

## 🎨 Why this project is intentionally multi-approach

Designed as a reference architecture to implement and compare multiple test designs, data sources, and execution environments on top of a single shared Page Object core. Here, I also tried nested data-driving: the first level comes from MySQL, Excel, or JSON, and the second level collects FIPS codes and data-drives link validation through REST API.
This style of data-driving is commonly avoided in real-time projects due to heavy load and fluctuating results, yet I gave it a try since this is a portfolio project—and it worked out. Because the framework includes the core structure, data-driven methods, and execution timing, it can also serve as a core layer for pivot testing in other projects. 

| Dimension | Typical project | What this project demonstrates |
|---|---|---|
| 🧪 Test framework | TestNG **or** Cucumber | **TestNG** and **Cucumber (BDD)** |
| 🗂️ Data-driven source | Usually MySQL | **Excel · JSON · MySQL (JDBC) · suite-XML parameters** |
| 🔗 Link check | REST API | **REST Assured** · **Chrome DevTools Protocol (CDP)** |
| 📊 Report | Extent or Allure | **Extent** (TestNG) and **Allure** (Cucumber) |
| 🖥️ Execution | Local first, then cloud | **Local · Selenium Grid (standalone / hub + nodes) · Docker · ☁️ Cloud** |
| 🌐 Browsers | Multiple browsers | **Chrome · Firefox · Edge** |
| 🚀 CI/CD | GitHub Actions | **GitHub Actions** (Docker + Selenium Grid on every push). Because the run is plain Maven and Docker, it can also be executed from **Jenkins** |

> Each approach runs on its own and has its own report, while all of them share one Page Object core.

---

## 🏛️ Architecture

The design follows the ISTQB **Generic Test Automation Architecture (gTAA)** idea of separating *what is tested* from *how it is driven*, in layers.

```mermaid
block-beta
  columns 4
  LB1["LAYER 1<br/>TEST SCRIPTS<br/>Test Definition + Execution"]
  block:B1:3
    columns 2
    T1["🧪 TestNG track → Extent Report<br/>TC1 · TC5–TC9 (Excel / JSON)<br/>TC2 · TC3 · TC3.1 · TC10 (MySQL)<br/>TC4 Master Parameterized"]
    T2["🥒 Cucumber BDD track → Allure Report<br/>48 state feature files, 8 regions<br/>Step definitions · Hooks<br/>Runners: Master · Latest · NewEngland · SouthAtlantic"]
  end
  LB2["LAYER 2<br/>BUSINESS LOGIC<br/>Page Object Model"]
  block:B2:3
    columns 3
    P1["Page1WelcomePage<br/>landing · GoToCountyExplorer"]
    P2["Page2CountyExpolorerPage<br/>select state · counties · FIPS"]
    P3["Page3CountyInfo<br/>county site · REST / CDP check"]
  end
  LB3["LAYER 3<br/>CORE LIBRARY<br/>reusable, test-independent"]
  block:B3:3
    columns 4
    C1["Driver & Configuration<br/>BaseTest · ConfigReader<br/>Local / Grid / Docker switch"]
    C2["Data Readers<br/>Excel · JSON · JDBC<br/>suite params"]
    C3["Reporting<br/>Listeners · ExternalReport<br/>State summary · failure categories"]
    C4["Resilience<br/>RetryFailedTest<br/>Screenshots · Hooks"]
  end
  LB4["LAYER 4<br/>ADAPTERS<br/>Test Adaptation"]
  block:B4:3
    columns 5
    A1["Selenium WebDriver<br/>Chrome · Firefox · Edge"]
    A2["REST Assured<br/>HTTP link check"]
    A3["Chrome DevTools<br/>CDP link check"]
    A4["JDBC · MySQL"]
    A5["Apache POI · Jackson<br/>Excel / JSON"]
  end
  LB5["EXECUTION<br/>ENVIRONMENTS"]
  ENV["Local · Selenium Grid · Docker Compose · ☁️ Cloud (GitHub Actions)"]:3
  LB6["TARGET"]
  SUT["🎯 System Under Test: explorer.naco.org + ~3,000 county websites"]:3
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

| Layer | Contents | gTAA mapping |
|---|---|---|
| **1 · Test Scripts** | TestNG classes (`TC1`–`TC10`), Cucumber features and step definitions, suite XMLs, runners | Test Definition + Test Execution |
| **2 · Business Logic** | Page Objects: `Page1WelcomePage` → `Page2CountyExpolorerPage` → `Page3CountyInfo` | Test Definition (business keywords) |
| **3 · Core Library** | `BaseTest`, `ConfigReader`, `AbstractComponents`, data readers, `Listeners`, `ExternalReport`, `RetryFailedTest` | Test Execution / shared services |
| **4 · Adapters** | Selenium WebDriver, REST Assured, CDP, JDBC, Apache POI, Jackson | Test Adaptation |

**Key design rule:** both tracks (TestNG and Cucumber) call the *same* Page Objects. Only the test layer and the report differ.

### Execution flow

```mermaid
flowchart LR
    A[Data source<br/>Excel / JSON / MySQL / XML param] --> B[Test class or Feature]
    B --> C[Page Objects]
    C --> D[Selenium: read counties + FIPS]
    D --> E{Link check}
    E -->|REST| F[REST Assured GET<br/>+ HTTP fallback]
    E -->|CDP| G[Chrome DevTools]
    F & G --> I[Assert HTTP 200]
    I --> J[Extent / Allure report + screenshots]
```

---

## 🧩 Approaches at a glance

### Data-driven sources

| Source | Where | Used by |
|---|---|---|
| 📗 Excel (Apache POI) | `USA_State.xlsx` | TC5 · TC7 · TC9 |
| 🟨 JSON (Jackson) | `src/test/resources/*.json` | TC1 · TC6 · TC8 |
| 🛢️ MySQL (JDBC) | table `USA` in schema `naco` | TC2 · TC3 · TC3.1 · TC10 · Cucumber |
| 🏷️ Parameterized | `stateList` parameter in suite XML | TC4 Master (any states, any split) |

### Execution modes

| Mode | Suite / runner | Report |
|---|---|---|
| TestNG, Chrome, parallel | `testng.xml` | Extent → `test-output/` |
| TestNG, Firefox | `testng-firefox.xml` | Extent → `test-output/` |
| TestNG, CDP link check | `testng-cdp.xml` | Extent → `test-output/` |
| Cucumber BDD | `src/test/java/runner/naco/*` | Allure → `allure-results/` |
| Selenium Grid | any suite with `-DrunOnGrid=true` | same as above |
| Docker Compose | `docker compose …` | Extent → `test-output/` |
| ☁️ Cloud: GitHub Actions | `.github/workflows/selenium-grid.yml` | artifacts of the run |

---

## 🛠️ Tech stack

| Area | Technology |
|---|---|
| Language / build | Java 17, Maven |
| UI automation | Selenium WebDriver 4.43, WebDriverManager |
| Test frameworks | TestNG 7.12, Cucumber 7.15 (JUnit runner, PicoContainer) |
| API / link check | REST Assured 5.4, Chrome DevTools Protocol |
| Data | Apache POI (Excel), Jackson (JSON), MySQL Connector/J (JDBC) |
| Reporting | Extent Reports 5, Allure 2.24 |
| Infrastructure | Selenium Grid 4, Docker & Docker Compose |
| CI/CD | GitHub Actions |

---

## 📁 Project structure

```
selenium-restapi-qa-framework/
├── src/
│   ├── main/java/naco/
│   │   ├── pageobject/              # Business logic: Page1, Page2, Page3
│   │   └── reusablecomponent/       # Core library
│   │       ├── BaseTest.java        #   driver factory (local / Grid, Chrome / Firefox / Edge)
│   │       ├── ConfigReader.java    #   env var → -D property → global.properties
│   │       ├── AbstractComponents.java  # explicit waits
│   │       ├── ExternalReport.java  #   Extent setup
│   │       ├── RetryFailedTest.java
│   │       └── listeners/Listeners.java # Extent logging, screenshots, failure classes, state summary
│   └── test/
│       ├── java/naco/
│       │   ├── testcases/           # TestNG: TC1 … TC10
│       │   ├── datadriven/          # ExcelReader, JsonReader, DataBaseReader
│       │   ├── StepDefinitionLatest/ # Cucumber steps
│       │   └── hooks/               # Cucumber Before/After + Allure screenshots
│       ├── java/runner/naco/        # Cucumber runners
│       └── resources/
│           ├── global.properties    # defaults
│           ├── *.json               # JSON test data
│           └── naco/CucumberFeature/ # 48 state feature files, 8 regions
├── testng.xml · testng-firefox.xml · testng-cdp.xml
├── USA_State.xlsx                   # Excel test data
├── docs/                            # HOW_TO_RUN.md
├── Dockerfile · docker-compose.yml · docker-entrypoint.sh
├── .github/workflows/selenium-grid.yml
└── pom.xml
```

---

## 🚀 Getting started

**Prerequisites:** JDK 17+, Maven 3.9+, Chrome and/or Firefox. MySQL is needed only for the DB-driven tests and the Cucumber track. Docker Desktop is needed only for the Docker run.

```bash
git clone https://github.com/KA0625/selenium-restapi-qa-framework.git
cd selenium-restapi-qa-framework
mvn clean test-compile
```

### Database (for DB-driven tests and Cucumber)
Create a MySQL schema named `naco` with a table `USA` that has a `StateCode` column. Never commit your password. Pass it at run time as shown below.

---

## ⚙️ Configuration

Every setting is resolved in this order: **environment variable → `-D` command-line property → `global.properties`**.

| Setting | `-D` property | Env variable | Default |
|---|---|---|---|
| Browser | `-Dbrowser` | `BROWSER` | `chrome` |
| Run on Grid | `-DrunOnGrid` | `RUN_ON_GRID` | `true` |
| Grid URL | `-DhubUrl` | `SELENIUM_HUB_URL` | `http://localhost:4444/wd/hub` |
| Link check method (`cdp` or anything else for REST) | `-DlinkCheck` | `LINK_CHECK` | REST Assured |
| Pinned browser version | `-DbrowserVersion` | `BROWSER_VERSION` | latest |
| Base URL | `-DbaseUrl` | `BASE_URL` | `https://explorer.naco.org` |
| DB URL / user / password | `-DdbUrl` `-DdbUser` `-DdbPassword` | `DB_URL` `DB_USER` `DB_PASSWORD` | local MySQL |
| Report file name | `-DreportName` | `REPORT_NAME` | name of the suite XML |

---

## ▶️ How to run

Quick start (TestNG, Chrome, local):

```bash
mvn clean test -DsuiteXmlFile=testng.xml -Dbrowser=chrome -DrunOnGrid=false -DdbPassword=<your-db-password>
```

📖 **Every run mode (Firefox, CDP, Cucumber + Allure, Selenium Grid, Docker, GitHub Actions) is in [docs/HOW_TO_RUN.md](docs/HOW_TO_RUN.md).**

---

## 📊 Reports

| Track | Report | Location | Contains |
|---|---|---|---|
| TestNG | **Extent (Spark)** | `test-output/<suite-name>.html` | dashboard, per-test log, failure screenshots, failure categories (Website Down / Timeout / SSL / Assertion), **per-state summary table** with pass, fail and time taken |
| Cucumber | **Allure** | `allure-results/` → `allure serve` | scenarios, steps, attached failure screenshots |

The Extent report is named after the suite file you ran (`testng.xml` → `testng.html`), so runs do not overwrite each other.

---

## 🔄 CI/CD

`.github/workflows/selenium-grid.yml` runs on **every push to `main`** (and on manual dispatch). It starts MySQL as a service, brings up the Selenium Grid in Docker, runs the suite, and publishes the results.

```mermaid
flowchart LR
    P[git push] --> G[GitHub Actions]
    G --> M[(MySQL service)]
    G --> D[Docker: Selenium Hub + Chrome node]
    D --> T[Maven test run]
    M --> T
    T --> R[Extent report artifact]
```
Secrets such as `MYSQL_ROOT_PASSWORD` are stored in **GitHub repository secrets**, never in the code.

---

## 🎬 Demo videos

| Demo | Link |
|---|---|
| 🧪 TestNG parallel execution + Extent report | <https://youtu.be/w9bJIOvSb-0> |
| 🥒 Cucumber (JUnit) execution + Allure report | <https://youtu.be/gN-vjj1KcRU> |
| 🐳 Docker + Selenium Grid execution | <https://youtu.be/1LFiWLF-zBs> |


---

## 📝 Known notes

- The link check treats anything other than HTTP **200** as a failure. Some county sites answer **403** to automated requests, or redirect with **301**, so a few failures are expected and reflect the site's behaviour, not a framework fault. Each failure is categorised and screenshotted in the report.
- Without `-DsuiteXmlFile`, Maven stops with `testSuiteXmlFiles0 has null value`.
- `runOnGrid` defaults to `true`. For a plain local run, pass `-DrunOnGrid=false`.

---

## 🧠 Skills demonstrated

`Page Object Model` · `Page Factory` · `Data-driven testing (Excel, JSON, JDBC, parameters)` · `BDD / Gherkin` · `Parallel execution` · `Selenium Grid` · `Docker` · `CI/CD` · `REST API validation` · `Chrome DevTools Protocol` · `Custom listeners & reporting` · `Retry & resilience` · `Layered architecture (ISTQB gTAA)`

---

## 👤 Author

**KA0625**
🔗 GitHub: [@KA0625](https://github.com/KA0625) · 💼 LinkedIn: <https://www.linkedin.com/in/aathirai-sethuraman/>

<div align="center">

⭐ If this project helped you, please consider giving it a star.

</div>
