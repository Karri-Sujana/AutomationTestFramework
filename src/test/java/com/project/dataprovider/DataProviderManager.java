package com.project.dataprovider;

import com.project.utils.SuiteDataResolver;
import com.project.utils.LoggerManager;
import org.testng.annotations.DataProvider;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * DataProviderManager — Parts 7-8: TestNG DataProvider using SuiteDataResolver.
 *
 * Usage in any test method:
 *   @Test(dataProvider = "dynamicDataProvider", dataProviderClass = DataProviderManager.class)
 *   public void myTest(Map<String, String> data) { ... }
 *
 * Resolution:
 *   1. Extracts method.getName() and method.getDeclaringClass().getSimpleName()
 *   2. Delegates to SuiteDataResolver for priority-based lookup
 *   3. Returns Map<String,String> per row — one execution per dataset row (Part 6)
 */
public class DataProviderManager {

    @DataProvider(name = "dynamicDataProvider", parallel = false)
    public static Object[][] getTestData(Method method) {
        String className  = method.getDeclaringClass().getSimpleName();
        String methodName = method.getName();

        LoggerManager.info("[DataProvider] Resolving data for: " + className + "#" + methodName);

        List<Map<String, String>> rows = SuiteDataResolver.resolve(className, methodName);

        LoggerManager.info("[DataProvider] " + rows.size() + " dataset(s) resolved for: "
            + className + "#" + methodName);

        return SuiteDataResolver.toDataProviderArray(rows);
    }
}
