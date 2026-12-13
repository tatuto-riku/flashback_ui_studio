package dev.tatutoriku.flashbackuistudio.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SyntaxHighlighter {
    static final int DEFAULT = 0xFFD9DEEA;
    static final int KEYWORD = 0xFFC792EA;
    static final int PROPERTY = 0xFF82AAFF;
    static final int NUMBER = 0xFFF78C6C;
    static final int COLOR = 0xFFC3E88D;
    static final int PUNCTUATION = 0xFF89A4C7;
    static final int COMMENT = 0xFF626B7D;

    private static final Set<String> KEYWORDS = Set.of("palette", "style", "layout");

    public static List<Span> highlight(String line) {
        List<Span> spans = new ArrayList<>();
        int index = 0;
        while (index < line.length()) {
            char character = line.charAt(index);

            if (character == '/' && index + 1 < line.length() && line.charAt(index + 1) == '/') {
                spans.add(new Span(index, line.length(), COMMENT));
                break;
            }
            if (character == '#') {
                int end = index + 1;
                while (end < line.length() && isHex(line.charAt(end))) {
                    end++;
                }
                spans.add(new Span(index, end, COLOR));
                index = end;
                continue;
            }
            if (Character.isDigit(character) || (character == '-' && index + 1 < line.length()
                    && Character.isDigit(line.charAt(index + 1)))) {
                int end = index + 1;
                while (end < line.length()) {
                    char next = line.charAt(end);
                    if (!Character.isDigit(next) && next != '.') {
                        break;
                    }
                    end++;
                }
                spans.add(new Span(index, end, NUMBER));
                index = end;
                continue;
            }
            if (Character.isLetter(character) || character == '_') {
                int end = index + 1;
                while (end < line.length()) {
                    char next = line.charAt(end);
                    if (!Character.isLetterOrDigit(next) && next != '_') {
                        break;
                    }
                    end++;
                }
                String word = line.substring(index, end);
                int color = KEYWORDS.contains(word) ? KEYWORD : propertyColor(line, end);
                spans.add(new Span(index, end, color));
                index = end;
                continue;
            }
            if ("{}[]=,;".indexOf(character) >= 0) {
                spans.add(new Span(index, index + 1, PUNCTUATION));
            } else {
                spans.add(new Span(index, index + 1, DEFAULT));
            }
            index++;
        }
        return merge(spans);
    }

    private static int propertyColor(String line, int wordEnd) {
        for (int index = wordEnd; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '=') {
                return PROPERTY;
            }
            if (!Character.isWhitespace(character)) {
                break;
            }
        }
        return DEFAULT;
    }

    private static List<Span> merge(List<Span> spans) {
        if (spans.isEmpty()) {
            return spans;
        }
        List<Span> merged = new ArrayList<>();
        Span current = spans.getFirst();
        for (int index = 1; index < spans.size(); index++) {
            Span next = spans.get(index);
            if (current.end() == next.start() && current.color() == next.color()) {
                current = new Span(current.start(), next.end(), current.color());
            } else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);
        return merged;
    }

    private static boolean isHex(char character) {
        return character >= '0' && character <= '9'
                || character >= 'a' && character <= 'f'
                || character >= 'A' && character <= 'F';
    }

    public record Span(int start, int end, int color) {
    }

    private SyntaxHighlighter() {
    }
}

