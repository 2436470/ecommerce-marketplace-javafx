package com.marketplace.products.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class AppPaths {
    private static final Path APP_DIR = Paths.get(System.getProperty("user.home"), ".marketplace-products");
    private static final Path IMAGE_DIR = APP_DIR.resolve("images");
    private static final Path DB_FILE = APP_DIR.resolve("products.db");

    private AppPaths() { }

    public static Path appDir() {
        create(APP_DIR);
        return APP_DIR;
    }

    public static Path imageDir() {
        create(IMAGE_DIR);
        return IMAGE_DIR;
    }

    public static Path dbFile() {
        appDir();
        return DB_FILE;
    }

    private static void create(Path path) {
        try {
            Files.createDirectories(path);
        } catch (Exception e) {
            throw new RuntimeException("Unable to create application directory: " + path, e);
        }
    }
}
