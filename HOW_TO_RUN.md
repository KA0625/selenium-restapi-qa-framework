# ▶️ How to Run

[← Back to README](../README.md)

All run modes of the framework in one place. Replace `<your-db-password>` with your own; never commit it.

**Contents:** [TestNG + Extent](#-1-testng--extent-report) · [CDP link check](#-2-link-check-through-cdp-instead-of-rest) · [Cucumber + Allure](#-3-cucumber--allure-report) · [Selenium Grid](#-4-selenium-grid) · [Docker](#-5-docker--selenium-grid) · [GitHub Actions](#-6-cloud-github-actions)

---

### 🧪 1. TestNG + Extent report

```bash
# Chrome, parallel, local
mvn clean test -DsuiteXmlFile=testng.xml -Dbrowser=chrome -DrunOnGrid=false -DdbPassword=<your-db-password>

# Firefox
mvn test -DsuiteXmlFile=testng-firefox.xml -Dbrowser=firefox -DrunOnGrid=false -DdbPassword=<your-db-password>
```

> Note: `-DsuiteXmlFile` is required, because the pom reads it. Running a bare `mvn test` will fail.

### 🔗 2. Link check through CDP (instead of REST)

```bash
mvn test -DsuiteXmlFile=testng-cdp.xml -Dbrowser=chrome -DrunOnGrid=false -DlinkCheck=cdp -DbrowserVersion=<your-chrome-major-version> -DdbPassword=<your-db-password>
```
CDP runs sequentially, because it uses the shared browser session. It works with Chrome only.

### 🥒 3. Cucumber + Allure report

Set the DB password as an environment variable first:
```bash
export DB_PASSWORD=<your-db-password>      # Windows: setx DB_PASSWORD "<your-db-password>"
```
Run a runner class (for example `NewEngland`) as JUnit from your IDE, or from Maven:
```bash
mvn test-compile exec:java -Dexec.mainClass=io.cucumber.core.cli.Main -Dexec.classpathScope=test \
  "-Dexec.args=--glue naco.StepDefinitionLatest --glue naco.hooks --plugin pretty src/test/resources/naco/CucumberFeature/NewEngland" \
  -Dbrowser=chrome -DrunOnGrid=false
```
Then view the report:
```bash
allure serve allure-results
```
> ⚠️ Allure report generation needs free disk space (about 5 GB for the full run).

### 🌐 4. Selenium Grid

**Standalone** (use a server jar that matches your Selenium version):
```bash
java -jar selenium-server-<version>.jar standalone
mvn test -DrunOnGrid=true -DhubUrl=http://localhost:4444/wd/hub -Dbrowser=chrome -DsuiteXmlFile=testng.xml -DdbPassword=<your-db-password>
```

**Hub + nodes** (Chrome and Firefox on separate machines):
```bash
java -jar selenium-server-<version>.jar hub
java -jar selenium-server-<version>.jar node --hub http://<hub-ip>:4444 --port 5555 --driver-implementation chrome  --max-sessions 2
java -jar selenium-server-<version>.jar node --hub http://<hub-ip>:4444 --port 5556 --driver-implementation firefox --max-sessions 2

mvn test -DrunOnGrid=true -DhubUrl=http://<hub-ip>:4444/wd/hub -Dbrowser=firefox -DsuiteXmlFile=testng.xml -DdbPassword=<your-db-password>
```
Open <http://localhost:4444/ui/> to watch sessions.

### 🐳 5. Docker + Selenium Grid

```bash
docker compose up -d selenium-hub chrome
docker compose run --rm -e DOCKER_MAVEN_ARGS="-DsuiteXmlFile=testng.xml -Dbrowser=chrome -DdbPassword=<your-db-password>" test-runner
docker compose down
```
💡 For a laptop, trim the `<test>` entries in `testng.xml` first. The full suite is heavy.
💡 Inside the container `localhost` is the container itself. To reach MySQL on your machine, set the DB URL to `host.docker.internal:3306`, or add a MySQL service to the compose file.

### ☁️ 6. Cloud: GitHub Actions

Nothing to run by hand. Every `git push` to `main` (or a manual **Run workflow** click in the Actions tab) starts `.github/workflows/selenium-grid.yml` on a GitHub-hosted runner. It starts MySQL, brings up the Dockerised Selenium Grid, runs the suite and publishes the results.

```bash
git add .
git commit -m "your message"
git push
```
If the push is rejected because GitHub has newer commits: `git pull --rebase origin main`, then `git push`.

Required repository secret: `MYSQL_ROOT_PASSWORD` (Settings → Secrets and variables → Actions).
