package com.triagecare.ai.protocol;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Lit un fichier de protocole fourni avec l'application : un en-tête délimité par {@code ---}
 * (clés {@code title}, {@code version}, {@code source}) suivi du texte en Markdown.
 */
public final class ProtocolFileParser {

    private static final String DELIMITER = "---";

    private ProtocolFileParser() {}

    public static ProtocolDocument parse(String file) {
        String[] lines = file.strip().split("\\R", -1);
        if (lines.length == 0 || !lines[0].strip().equals(DELIMITER)) {
            throw new IllegalArgumentException("En-tête de protocole manquant (première ligne attendue : ---)");
        }
        Map<String, String> header = new HashMap<>();
        int line = 1;
        while (line < lines.length && !lines[line].strip().equals(DELIMITER)) {
            int colon = lines[line].indexOf(':');
            if (colon > 0) {
                header.put(lines[line].substring(0, colon).strip(), lines[line].substring(colon + 1).strip());
            }
            line++;
        }
        if (line == lines.length) {
            throw new IllegalArgumentException("En-tête de protocole non terminé (ligne --- attendue)");
        }
        String content = String.join("\n", Arrays.asList(lines).subList(line + 1, lines.length)).strip();
        return new ProtocolDocument(required(header, "title"), required(header, "version"),
                required(header, "source"), content);
    }

    private static String required(Map<String, String> header, String key) {
        String value = header.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("En-tête de protocole incomplet : « " + key + " » manquant");
        }
        return value;
    }
}
