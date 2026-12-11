# prl-cos-api

[![Build Status](https://travis-ci.org/hmcts/prl-cos-api.svg?branch=master)](https://travis-ci.org/hmcts/prl-cos-api)

## Notes

This is manage order changes base branch test.

Update with master - Respondent dynamic task list with stop representation.

Since Spring Boot 2.1 bean overriding is disabled. If you want to enable it you will need to set `spring.main.allow-bean-definition-overriding` to `true`.


JUnit 5 is now enabled by default in the project. Please refrain from using JUnit4 and use the next generation

## Building and deploying the application

### Building the application

The project uses [Gradle](https://gradle.org) as a build tool. It already contains
`./gradlew` wrapper script, so there's no need to install gradle.

To build the project execute the following command:

```bash
  ./gradlew build
```

### Running the application with RSE CFT Lib
[cftlib](https://github.com/hmcts/rse-cft-lib) is a Gradle plugin that provides a local CCD/ExUI environment
in which `prl-cos-api` can be developed and tested.

See [RSE CFT lib](docs/cftlib.md) for instructions on how to set up and run `prl-cos-api` with the plugin.

See [Exception records](docs/exception-records.md#create-a-local-test-record-and-attach-it)
for the local script and XUI steps to create a bulk-scan test record and attach
its documents to a case.

### Running the application

Create the image of the application by executing the following command:

```bash
  ./gradlew assemble
```

Create docker image:

```bash
  docker compose build
```

Run the distributions (created in `build/install/prl-cos-api` directory)
by executing the following command:

```bash
  docker compose up
```

This will start the API container exposing the application's port
(set to `4044` in this template app).

In order to test if the application is up, you can call its health endpoint:

```bash
  curl http://localhost:4044/health
```

You should get a response similar to this:

```
  {"status":"UP","diskSpace":{"status":"UP","total":249644974080,"free":137188298752,"threshold":10485760}}
```

### Alternative script to run application

To skip all the setting up and building, just execute the following command:

```bash
./bin/run-in-docker.sh
```

For more information:

```bash
./bin/run-in-docker.sh -h
```

Script includes bare minimum environment variables necessary to start api instance. Whenever any variable is changed or any other script regarding docker image/container build, the suggested way to ensure all is cleaned up properly is by this command:

```bash
docker-compose rm
```

It clears stopped containers correctly. Might consider removing clutter of images too, especially the ones fiddled with:

```bash
docker images

docker image rm <image-id>
```

## 🛡️ Quality & Coverage Tools
To maintain our 80% coverage standard and reduce CI/CD feedback loops, this project includes a local Quality Gate.
By default, local commits remain fast. You can "Opt-In" to the coverage gate so it runs automatically every time you hit commit.

Note on Workflow: By default, the Quality Gate is DISABLED to keep your local development fast. We recommend enabling it `gate-on` when working on feature-complete code to catch coverage gaps early and avoid CI failures.

### 📊 Local Coverage Reports
Run these commands to get instant, color-coded coverage feedback in your terminal:

Check Total Project: `./gradlew testWithCoverage`
Check Specific Class: `./gradlew testWithCoverage -Ptarget=MyClassName`
Check Multiple Classes: `./gradlew testWithCoverage -Ptarget=ClassA,ClassB`

> Note: The "Targeted" mode provides a line-by-line breakdown of missed instructions and branches.
>
> Note: The local coverage score is a JaCoCo/diff approximation intended to catch obvious gaps before CI. It reports covered units as executable lines plus conditions. Sonar remains the authoritative CI score, so very small percentage differences can occur.
>
🕹️ Control Aliases
To make toggling the gate easy, add these to your shell profile (~/.zshrc or ~/.bash_profile):

# Coverage Gate Controls
```
alias gate-on='git rev-parse --is-inside-work-tree >/dev/null 2>&1 && { touch "$(git rev-parse --show-toplevel)/.run-coverage-on-commit" && echo "🛡️  Coverage Gate: ENABLED"; } || echo "❌ Not in a git repo"'
alias gate-off='git rev-parse --is-inside-work-tree >/dev/null 2>&1 && { rm -f "$(git rev-parse --show-toplevel)/.run-coverage-on-commit" && echo "🔓  Coverage Gate: DISABLED"; } || echo "❌ Not in a git repo"'
alias gate-status='git rev-parse --is-inside-work-tree >/dev/null 2>&1 && { [ -f "$(git rev-parse --show-toplevel)/.run-coverage-on-commit" ] && echo "🛡️  ON" || echo "🔓  OFF"; } || echo "❌ Not in a git repo"'
```
`gate-on`: Enables the gate. Commits will be blocked if coverage is below 80%.
`gate-off`: Disables the gate for fast, unverified commits.
`gate-status`: Check if the guard is currently active.

Terminal Setup: After adding the aliases above, restart the IntelliJ terminal or run:

```bash
source ~/.zshrc
```

💻 IntelliJ Integration
The Quality Gate is fully compatible with the IntelliJ IDEA commit workflow.

The "Emergency" Skip: If the gate is ON but you need to bypass it for a single commit (e.g., a README typo), click the Gear Icon ⚙️ in the Commit window and uncheck "Run Git hooks".

UI Refresh: If you toggle the gate in the terminal and IntelliJ doesn't seem to notice, right-click the project root and select "Reload from Disk".

### ⚓ Git Pre-commit Hook (Opt-In)
The shared coverage plugin provides a Git pre-commit hook installer to help prevent "Red" builds in SonarQube. By default, local commits remain fast and skip the coverage check.

* **Installation:** Run `./gradlew installCoverageGateHook` to install or refresh the local hook.
* **Enable the gate:** Run `gate-on`. Commits will then run `./gradlew testWithCoverage`.
* **Disable the gate:** Run `gate-off`. Commits will skip the local coverage check.
* The "Emergency" Skip: If the gate is ON but you need to bypass it for a single commit (e.g., a README typo), click the Gear Icon ⚙️ in the Commit window and uncheck "Run Git hooks".

UI Refresh: If you toggle the gate and IntelliJ doesn't notice, right-click the project root and select "Reload from Disk".

There is no need to remove postgres and java or similar core images.

### Troubleshooting & Performance
First Run: The first time you run a verified commit, Gradle may take a moment to start the daemon. Subsequent runs will be faster.

JVM Crashes (Apple Silicon): If you encounter a SIGSEGV during the coverage task on a Mac, try running with:
`./gradlew build -Dorg.gradle.jvmargs="-XX:-TieredCompilation"`

Manual Refresh: If the hook isn't firing as expected, you can force a fresh installation of the logic with:
`./gradlew installCoverageGateHook`

### Managing Preview environment PODs
Make sure you have added the label 'enable_keep_helm' while creating the PR. Otherwise, add the label and re-trigger the build.

## Testing with prl-ccd-definition

### If your ticket doesn’t require changes in the prl-ccd-definition
No changes are needed in this repository, and everything will be set automatically.

### If your ticket includes changes in the prl-ccd-definition
Create a new label in lines of `"pr-defs:pr-2878` # Replace `2878` with the PR number of the prl-ccd-definition update you want to test against this repo

## Running Functional Tests Locally
It's possible to run functional tests locally against your local prl-cos-api instance. To do this you'll need to run the following

Spin up a local instance of prl-cos-api with the following command:
`./gradlew bootWithCCD`

Afterwords in a different Terminal window or within IntelliJ you can run the functional tests with the following command:
`./gradlew localFunctionalTests`

You'll get a report of the functional tests in the `build/reports/tests/test/index.html` file.
This method also allows for individual functional tests to be run as long as bootWithCCD is running in the background.

## Running Functional Tests against AAT
Just need to set the TEST_URL
eg:
export TEST_URL=http://prl-cos-aat.service.core-compute-aat.internal
export test_environment=aat
./gradlew localFunctionalTests --tests "*CitizenCaseUpdateControllerFunctionalTest*" --rerun-tasks

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details
