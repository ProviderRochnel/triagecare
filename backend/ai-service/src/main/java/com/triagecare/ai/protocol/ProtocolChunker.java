package com.triagecare.ai.protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Découpe un protocole en passages pour le RAG. Chaque titre Markdown ouvre une section ; le nom
 * de section suit la hiérarchie des titres (« Évaluer la fièvre › Durée ») pour que la source citée
 * par l'IA soit lisible. Une section trop longue est coupée aux paragraphes, puis aux phrases.
 */
public final class ProtocolChunker {

    /** Passage d'un protocole : nom de section et texte. */
    public record Chunk(String section, String content) {}

    static final String UNTITLED_SECTION = "Texte";
    private static final int MAX_SECTION_LENGTH = 300;
    private static final int MAX_HEADING_LEVEL = 6;
    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.+?)\\s*#*$");
    private static final Pattern PARAGRAPH_BREAK = Pattern.compile("\\n\\s*\\n");
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?;:])\\s+");

    private final int maxChars;

    public ProtocolChunker(int maxChars) {
        if (maxChars < 100) {
            throw new IllegalArgumentException("Taille de passage trop petite : " + maxChars);
        }
        this.maxChars = maxChars;
    }

    public List<Chunk> split(String text) {
        List<Chunk> chunks = new ArrayList<>();
        String[] headings = new String[MAX_HEADING_LEVEL + 1];
        String section = UNTITLED_SECTION;
        StringBuilder body = new StringBuilder();
        for (String line : text.split("\\R")) {
            Matcher heading = HEADING.matcher(line.strip());
            if (heading.matches()) {
                addSection(section, body, chunks);
                body.setLength(0);
                int level = heading.group(1).length();
                headings[level] = heading.group(2);
                for (int deeper = level + 1; deeper <= MAX_HEADING_LEVEL; deeper++) {
                    headings[deeper] = null;
                }
                section = sectionName(headings);
            } else {
                body.append(line).append('\n');
            }
        }
        addSection(section, body, chunks);
        return chunks;
    }

    /** Titres de niveau 2 et plus ; à défaut le titre de niveau 1, qui est souvent celui du document. */
    private static String sectionName(String[] headings) {
        StringJoiner path = new StringJoiner(" › ");
        for (int level = 2; level <= MAX_HEADING_LEVEL; level++) {
            if (headings[level] != null) {
                path.add(headings[level]);
            }
        }
        String name = path.length() > 0 ? path.toString() : headings[1] != null ? headings[1] : UNTITLED_SECTION;
        return name.length() <= MAX_SECTION_LENGTH ? name : name.substring(0, MAX_SECTION_LENGTH - 1) + "…";
    }

    private void addSection(String section, CharSequence body, List<Chunk> chunks) {
        String text = body.toString().strip();
        if (text.isEmpty()) {
            return;
        }
        StringBuilder current = new StringBuilder();
        for (String paragraph : PARAGRAPH_BREAK.split(text)) {
            String trimmed = paragraph.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > maxChars) {
                flush(section, current, chunks);
                splitLongParagraph(section, trimmed, chunks);
            } else if (current.length() + 2 + trimmed.length() > maxChars) {
                flush(section, current, chunks);
                current.append(trimmed);
            } else {
                if (!current.isEmpty()) {
                    current.append("\n\n");
                }
                current.append(trimmed);
            }
        }
        flush(section, current, chunks);
    }

    private void splitLongParagraph(String section, String paragraph, List<Chunk> chunks) {
        StringBuilder current = new StringBuilder();
        for (String sentence : SENTENCE_END.split(paragraph)) {
            String rest = sentence;
            while (rest.length() > maxChars) {
                flush(section, current, chunks);
                chunks.add(new Chunk(section, rest.substring(0, maxChars).strip()));
                rest = rest.substring(maxChars);
            }
            if (current.length() + 1 + rest.length() > maxChars) {
                flush(section, current, chunks);
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(rest);
        }
        flush(section, current, chunks);
    }

    private static void flush(String section, StringBuilder current, List<Chunk> chunks) {
        String text = current.toString().strip();
        if (!text.isEmpty()) {
            chunks.add(new Chunk(section, text));
        }
        current.setLength(0);
    }
}
