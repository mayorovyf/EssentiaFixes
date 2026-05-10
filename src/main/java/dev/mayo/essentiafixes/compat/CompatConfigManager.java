package dev.mayo.essentiafixes.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CompatConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIRECTORY = Path.of("config", "essentiafixes");
    private static final Path CONFIG_FILE = CONFIG_DIRECTORY.resolve("compat.json");

    private final Logger logger;

    public CompatConfigManager(Logger logger) {
        this.logger = logger;
    }

    public CompatConfig loadOrCreate() {
        try {
            Files.createDirectories(CONFIG_DIRECTORY);
            if (!Files.exists(CONFIG_FILE)) {
                CompatConfig defaults = CompatConfig.defaults();
                write(defaults);
                return defaults;
            }

            try (Reader reader = Files.newBufferedReader(CONFIG_FILE)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                CompatConfig loaded = CompatConfig.fromJson(json);
                write(loaded);
                return loaded;
            }
        } catch (IOException | IllegalStateException exception) {
            logger.error("Failed to load compat config, using defaults.", exception);
            return CompatConfig.defaults();
        }
    }

    private void write(CompatConfig config) throws IOException {
        try (Writer writer = Files.newBufferedWriter(CONFIG_FILE)) {
            GSON.toJson(config, writer);
        }
    }
}
