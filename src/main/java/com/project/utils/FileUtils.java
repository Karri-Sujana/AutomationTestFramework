package com.project.utils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * General-purpose file system utilities.
 */
public final class FileUtils {

    private FileUtils() {}

    public static String readFile(String path) {
        try {
            return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file: " + path, e);
        }
    }

    public static void writeFile(String path, String content) {
        try {
            Path p = Paths.get(path);
            Files.createDirectories(p.getParent());
            Files.write(p, content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("Failed to write file: " + path, e);
        }
    }

    public static void appendToFile(String path, String content) {
        try {
            Files.write(Paths.get(path), content.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.APPEND, StandardOpenOption.CREATE);
        } catch (IOException e) {
            throw new RuntimeException("Failed to append to file: " + path, e);
        }
    }

    public static boolean fileExists(String path) {
        return Files.exists(Paths.get(path));
    }

    public static void createDirectory(String path) {
        try {
            Files.createDirectories(Paths.get(path));
        } catch (IOException e) {
            throw new RuntimeException("Failed to create directory: " + path, e);
        }
    }

    public static void deleteFile(String path) {
        try {
            Files.deleteIfExists(Paths.get(path));
        } catch (IOException e) {
            LoggerManager.warn("Could not delete file: " + path);
        }
    }

    public static List<String> listFiles(String directory, String extension) {
        try (Stream<Path> walk = Files.walk(Paths.get(directory))) {
            return walk
                .filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(extension))
                .map(Path::toString)
                .collect(Collectors.toList());
        } catch (IOException e) {
            throw new RuntimeException("Failed to list files in: " + directory, e);
        }
    }

    public static long getFileSizeBytes(String path) {
        try {
            return Files.size(Paths.get(path));
        } catch (IOException e) {
            return -1;
        }
    }

    public static String getFileExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot >= 0 ? fileName.substring(dot + 1) : "";
    }
}
