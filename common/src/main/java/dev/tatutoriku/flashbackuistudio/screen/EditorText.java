package dev.tatutoriku.flashbackuistudio.screen;

/** Plain-text helpers for the code editor (no ImGui dependency, so they are unit-testable). */
public final class EditorText {
    /** Indentation for the line started by the newline just before {@code cursor}. */
    public static String indentAfterNewline(String text, int cursor) {
        int lineStart = cursor >= 2 ? text.lastIndexOf('\n', cursor - 2) + 1 : 0;
        String previous = text.substring(lineStart, cursor - 1);
        int end = 0;
        while (end < previous.length() && (previous.charAt(end) == ' ' || previous.charAt(end) == '\t')) {
            end++;
        }
        String indent = previous.substring(0, end);
        int comment = previous.indexOf("//");
        String code = (comment >= 0 ? previous.substring(0, comment) : previous).trim();
        if (code.endsWith("{")) {
            indent += "  ";
        }
        return indent;
    }

    public static int byteToCharIndex(String text, int byteOffset) {
        if (byteOffset <= 0) {
            return 0;
        }
        int bytes = 0;
        for (int index = 0; index < text.length(); index++) {
            if (bytes >= byteOffset) {
                return index;
            }
            char character = text.charAt(index);
            if (character < 0x80) {
                bytes += 1;
            } else if (character < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(character)) {
                bytes += 4;
                index++;
            } else {
                bytes += 3;
            }
        }
        return text.length();
    }

    private EditorText() {
    }
}
