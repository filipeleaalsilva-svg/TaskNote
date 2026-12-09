package com.leal.tasknote;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetJsonTest {

    private static final Path RESOURCES = Paths.get("src/main/resources");

    @Test
    void everyJsonResourceParses() throws IOException {
        try (Stream<Path> files = Files.walk(RESOURCES)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".json") || f.getFileName().toString().equals("mcmod.info") || f.getFileName().toString().equals("pack.mcmeta"))::iterator) {
                try (Reader r = Files.newBufferedReader(p)) {
                    new JsonParser().parse(r);
                } catch (Exception e) {
                    throw new AssertionError("Invalid JSON in " + p, e);
                }
            }
        }
    }

    @Test
    void clipboardTextureAndLangFilesExist() throws IOException {
        assertTrue(Files.exists(RESOURCES.resolve("assets/tasknote/logo.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/tasknote/textures/items/clipboard.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/tasknote/models/item/clipboard.json")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/tasknote/recipes/clipboard.json")));
        Path enLang = RESOURCES.resolve("assets/tasknote/lang/en_us.lang");
        Path ptLang = RESOURCES.resolve("assets/tasknote/lang/pt_br.lang");
        assertTrue(Files.exists(enLang));
        assertTrue(Files.exists(ptLang));

        java.util.Set<String> enKeys = readLangKeys(enLang);
        java.util.Set<String> ptKeys = readLangKeys(ptLang);
        org.junit.jupiter.api.Assertions.assertEquals(enKeys, ptKeys, "en_us.lang and pt_br.lang must have identical keys");
    }

    private static java.util.Set<String> readLangKeys(Path file) throws IOException {
        java.util.Set<String> keys = new java.util.TreeSet<String>();
        for (String line : Files.readAllLines(file, java.nio.charset.StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                int eq = trimmed.indexOf('=');
                if (eq > 0) {
                    keys.add(trimmed.substring(0, eq).trim());
                }
            }
        }
        return keys;
    }
}
