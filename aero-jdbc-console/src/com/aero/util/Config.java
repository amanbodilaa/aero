package com.aero.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    private static final Properties properties = new Properties();

    static {
        File configFile = new File("config/app.properties");
        if (configFile.exists()) {
            try (InputStream in = new FileInputStream(configFile)) {
                properties.load(in);
            } catch (IOException e) {
                System.err.println("Warning: Could not read config/app.properties: " + e.getMessage());
            }
        }
    }

    public static String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public static String getDbUrl() {
        return get("db.url", "jdbc:postgresql://localhost:5432/aero?currentSchema=aero,public");
    }

    public static String getDbUser() {
        return get("db.user", "aero_app");
    }

    public static String getDbPassword() {
        String envPass = System.getenv("AERO_DB_PASSWORD");
        if (envPass != null) {
            return envPass;
        }
        return get("db.password", "");
    }

    public static String getFilestoreDir() {
        return get("filestore.dir", "filestore");
    }

    public static String getExportDir() {
        return get("export.dir", "exports");
    }

    public static String getOutboxDir() {
        return get("outbox.dir", "outbox");
    }

    public static String getLogFile() {
        return get("log.file", "logs/app.log");
    }
}
