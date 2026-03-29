# NXG Automation Framework — Fixed & Extended

Enterprise-grade AI-powered Selenium + TestNG framework.  
Target site: **https://artoftesting.com/samplesiteforselenium**

---

## Quick Start

```bash
# 1. Compile and run all tests (Chrome, headed)
mvn clean test

# 2. Run headless (CI-friendly)
mvn clean test -Pheadless

# 3. Smoke tests only
mvn clean test -Psmoke

# 4. Full regression
mvn clean test -Pregression

# 5. Override browser at runtime
mvn clean test -Dbrowser=FIREFOX

# 6. Override base URL
mvn clean test -Dbase.url=https://artoftesting.com/samplesiteforselenium
```

---

## Prerequisites

| Tool    | Version  |
|---------|----------|
| Java    | 17+      |
| Maven   | 3.8+     |
| Chrome  | Latest   |
| (Optional) Firefox | Latest |

WebDriverManager downloads the matching ChromeDriver automatically — no manual driver setup needed.

---

## Project Structure

```
src/
├── main/java/com/project/
│   ├── actions/          WebActions.java               — public action API for page objects
│   ├── ai/               SmartWaitEngine.java           — condition-based waits (no Thread.sleep)
│   │                     SelfHealingManager.java        — automatic locator recovery
│   │                     FailureAnalyzer.java           — categorised failure diagnostics
│   ├── assertions/       AssertFunctions.java           — enhanced TestNG assertions with reporting
│   ├── config/           ConfigManager.java             — config.properties + -D + env var loading
│   ├── constants/        Browser, TestExecutionMode...  — type-safe enums
│   ├── core/             IWebActionManager, ...         — contracts / interfaces
│   ├── dataprovider/     Excel, CSV, JSON readers       — test data providers
│   ├── driver/           DriverManager (ThreadLocal)    — parallel-safe WebDriver
│   │                     DriverFactory                  — browser instantiation
│   │                     BrowserManager                 — navigation utilities
│   ├── engine/           FrameworkInitializer           — one-time bootstrap
│   │                     TestManager                    — per-test lifecycle
│   │                     ExecutionEngine                — programmatic TestNG suite builder
│   ├── executor/         NXGTestExecutor                — fluent execution API
│   │                     RunTESTNG                      — CLI/Maven entry point
│   ├── listeners/        RetryListener.java             — IAnnotationTransformer (global retry)
│   │                     TestListener.java              — ITestListener (screenshots, reports)
│   ├── reporting/        AllureResultManager            — Allure 2.x backend
│   │                     ExtentResultManager            — ExtentReports v5 backend
│   │                     ReportManager                  — dynamic backend selector
│   ├── selenium/         SeleniumWebActionManager       — Selenium 4 implementation
│   └── utils/            LoggerManager, RetryAnalyzer,
│                         ScreenshotUtils, TestUtility...
│
└── test/java/com/project/
    ├── pages/            SampleSitePage.java            — artoftesting.com page object
    ├── tests/            BaseTest.java                  — abstract base (lifecycle hooks)
    │                     HomePageTest.java              — element presence (10 tests)
    │                     ButtonTest.java                — click validation (5 tests)
    │                     TextBoxTest.java               — text input (7 tests)
    │                     DropdownTest.java              — dropdown selection (6 tests)
    │                     RadioButtonTest.java           — radio buttons (6 tests)
    │                     CheckboxTest.java              — checkboxes (8 tests)
    │                     AlertTest.java                 — alerts/confirms (6 tests)
    │                     FormTest.java                  — form fill (6 tests)
    │                     NavigationTest.java            — navigation/URL (7 tests)
    │                     EndToEndTest.java              — full user journey (4 tests)
    │                     LoginTest.java                 — entry point check (2 tests)
    └── resources/testdata/ artoftest_data.json / .csv  — test data files
```

**Total: 67 @Test methods across 11 test classes**

---

## Configuration

Edit `src/main/resources/config.properties`:

```properties
# Browser
browser=CHROME                          # CHROME | FIREFOX | EDGE | CHROME_HEADLESS
headless=false

# Target site
base.url=https://artoftesting.com/samplesiteforselenium

# Timeouts
explicit.wait.seconds=20
page.load.timeout.seconds=60

# Retry (0 = disabled)
retry.count=1

# Reporting: ALLURE | EXTENT | BOTH | NONE
report.type=EXTENT
report.output.path=reports/extent

# Screenshots on failure
screenshot.for=FAIL
screenshot.path=screenshots

# AI self-healing
self.healing.enabled=true
```

---

## Fixes Applied (from original uploaded framework)

| # | Issue | Fix |
|---|-------|-----|
| 1 | Tests in `src/main/java` — Maven never finds them | Moved to `src/test/java` |
| 2 | `src/test/java` completely empty | Populated with 11 test classes + page object |
| 3 | `RetryAnalyzer` registered as `<listener>` (wrong interface) | Replaced with `RetryListener` (IAnnotationTransformer) |
| 4 | No global retry wiring | Created `RetryListener` — auto-applies to every @Test |
| 5 | No `TestListener` for screenshot/report events | Created `TestListener` (ITestListener) |
| 6 | Duplicate `allure-testng` at conflicting versions | Removed duplicate, single 2.25.0 declaration |
| 7 | `ch.randelshofer:org.monte.media` unavailable on Maven Central | Removed; kept only stephenc repackage |
| 8 | `systemPropertyVariables` block commented out | Restored — `-Dbrowser=` CLI flags now work |
| 9 | `base.url=https://your-app-url.com` placeholder | Set to artoftesting.com target |
| 10 | `@Listeners(RetryAnalyzer.class)` on BaseTest — wrong interface | Removed from BaseTest |
| 11 | Monte imports directly in ScreenRecordingUtils — ClassNotFound | Changed to reflection-based loading |
| 12 | Unused `MediaEntityBuilder` import in ExtentResultManager | Removed |
| 13 | Ambiguous `NoSuchElementException` (java.util vs selenium) | Removed conflicting java.util import |

---

## AI Modules Integration

| Module | How It's Used |
|--------|--------------|
| **SmartWaitEngine** | Called inside every `SeleniumWebActionManager` action — `waitForVisible()`, `waitForClickable()` before every click/input/select. Zero Thread.sleep calls. |
| **FailureAnalyzer** | Automatically invoked in `TestManager.handleFailure()` on every test failure. Categorises exception, suggests fix, attaches to Extent/Allure report. |
| **SelfHealingManager** | Available opt-in. Call `selfHealingManager.findWithHealing(By)` in page objects when a locator is known to be brittle. |

---

## Reports

After `mvn clean test`:

- **ExtentReports HTML**: `reports/extent/ExtentReport_<timestamp>.html` — open directly in browser
- **Allure results**: `reports/allure-results/` — view with `allure serve reports/allure-results`
- **Screenshots**: `screenshots/` — captured on every test failure
- **Logs**: `logs/nxg-framework.log` + `logs/nxg-failures.log`

---

## Running Specific Groups

```bash
# Smoke only
mvn clean test -Psmoke

# Regression
mvn clean test -Pregression

# Single test class
mvn clean test -Dtest=ButtonTest

# Single method
mvn clean test -Dtest=ButtonTest#testSingleClickButton
```
