package eventmangementsystem.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads the connection settings from db.properties (in the project folder,
 * next to build.xml). Keeping them in a file means the Atlas password is
 * never written inside the Java code.
 */
public class DatabaseConfig {

    private final String localUri;
    private final String sharedUri;
    private final String databaseName;

    public DatabaseConfig(String path) {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(path)) {
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path
                    + " - copy db.properties into the project folder (next to build.xml).", e);
        }
        localUri = p.getProperty("local.uri", "mongodb://localhost:27017");
        sharedUri = p.getProperty("shared.uri");
        databaseName = p.getProperty("db.name", "EventManagementDB");
        if (sharedUri == null || sharedUri.isBlank()) {
            throw new IllegalStateException("shared.uri is missing in " + path);
        }
    }

    public String getLocalUri() { return localUri; }
    public String getSharedUri() { return sharedUri; }
    public String getDatabaseName() { return databaseName; }
}
