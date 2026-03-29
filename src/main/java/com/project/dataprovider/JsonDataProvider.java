package com.project.dataprovider;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.config.ConfigManager;
import com.project.utils.LoggerManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

/**
 * Reads test data from JSON files using Jackson.
 *
 * <p>Supports three JSON structures:</p>
 * <ul>
 *   <li>Array of objects: {@code [ {"key":"val"}, ... ]}</li>
 *   <li>Object with named array: {@code { "LoginTests": [ ... ] }}</li>
 *   <li>Strongly-typed POJO binding via {@link #getDataAs(Class)}</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 *   JsonDataProvider provider = new JsonDataProvider("testdata.json");
 *
 *   // Array at root
 *   List&lt;Map&lt;String,Object&gt;&gt; rows = provider.getDataList();
 *
 *   // Named section
 *   List&lt;Map&lt;String,Object&gt;&gt; rows = provider.getSectionData("LoginTests");
 *
 *   // POJO binding
 *   List&lt;LoginTestData&gt; rows = provider.getDataAs(LoginTestData.class);
 * </pre>
 */
public class JsonDataProvider {

    private final String filePath;
    private final ObjectMapper mapper;

    public JsonDataProvider(String fileName) {
        ConfigManager config = ConfigManager.getInstance();
        this.filePath = Paths.get(config.getTestDataPath(), fileName).toString();
        this.mapper   = new ObjectMapper();
    }

    public JsonDataProvider(String basePath, String fileName) {
        this.filePath = Paths.get(basePath, fileName).toString();
        this.mapper   = new ObjectMapper();
    }

    // ------------------------------------------------------------------ //
    //  Core read methods
    // ------------------------------------------------------------------ //

    /**
     * Read the root of the JSON file as a list of maps.
     * Expects the root element to be a JSON array.
     */
    public List<Map<String, Object>> getDataList() {
        try {
            List<Map<String, Object>> data = mapper.readValue(
                new File(filePath),
                new TypeReference<List<Map<String, Object>>>() {}
            );
            LoggerManager.info("JSON: loaded " + data.size() + " items from: " + filePath);
            return data;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read JSON file: " + filePath, e);
        }
    }

    /**
     * Read a named section from a JSON object (the section must be an array).
     *
     * @param sectionKey the key in the root JSON object
     * @return list of maps for that section
     */
    public List<Map<String, Object>> getSectionData(String sectionKey) {
        try {
            JsonNode root    = mapper.readTree(new File(filePath));
            JsonNode section = root.get(sectionKey);
            if (section == null || !section.isArray()) {
                throw new IllegalArgumentException("Section '" + sectionKey + "' not found or not an array");
            }
            List<Map<String, Object>> data = mapper.convertValue(
                section, new TypeReference<List<Map<String, Object>>>() {}
            );
            LoggerManager.info("JSON: loaded " + data.size() + " items from section '" + sectionKey + "'");
            return data;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read JSON section '" + sectionKey + "': " + filePath, e);
        }
    }

    /**
     * Deserialise the root JSON array directly into a list of POJOs.
     *
     * @param pojoClass the target class
     * @param <T>       type parameter
     * @return list of POJOs
     */
    public <T> List<T> getDataAs(Class<T> pojoClass) {
        try {
            return mapper.readValue(
                new File(filePath),
                mapper.getTypeFactory().constructCollectionType(List.class, pojoClass)
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to deserialise JSON to " + pojoClass.getSimpleName(), e);
        }
    }

    /**
     * Read the whole JSON file as a raw {@link JsonNode} for custom traversal.
     */
    public JsonNode getRawTree() {
        try {
            return mapper.readTree(new File(filePath));
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON file: " + filePath, e);
        }
    }

    /**
     * Convert list data to TestNG {@code @DataProvider} compatible 2D array.
     *
     * @param sectionKey section name (pass null for root array)
     * @return Object[][] where each row is {@code Object[]{Map<String,Object>}}
     */
    public Object[][] getDataProviderArray(String sectionKey) {
        List<Map<String, Object>> rows = sectionKey != null
            ? getSectionData(sectionKey)
            : getDataList();

        Object[][] result = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) {
            result[i][0] = rows.get(i);
        }
        return result;
    }

    /**
     * Read a specific string value by dot-notation path.
     * E.g. {@code getValue("user.credentials.password")}
     */
    public String getValue(String dotPath) {
        try {
            JsonNode node = getRawTree();
            for (String key : dotPath.split("\\.")) {
                node = node.get(key);
                if (node == null) return null;
            }
            return node.asText();
        } catch (Exception e) {
            LoggerManager.warn("JSON: could not resolve path: " + dotPath);
            return null;
        }
    }
}
