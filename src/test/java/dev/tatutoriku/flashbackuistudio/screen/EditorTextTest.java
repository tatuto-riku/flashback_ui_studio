package dev.tatutoriku.flashbackuistudio.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EditorTextTest {
    @Test
    void keepsIndentOfPreviousLine() {
        String text = "palette {\n  accent = #fff;\n";
        assertEquals("  ", EditorText.indentAfterNewline(text, text.length()));
    }

    @Test
    void indentsOneLevelAfterOpeningBrace() {
        String text = "style {\n";
        assertEquals("  ", EditorText.indentAfterNewline(text, text.length()));
        String nested = "    block { // comment\n";
        assertEquals("      ", EditorText.indentAfterNewline(nested, nested.length()));
    }

    @Test
    void noIndentAtTopLevel() {
        assertEquals("", EditorText.indentAfterNewline("\n", 1));
        assertEquals("", EditorText.indentAfterNewline("}\n", 2));
    }

    @Test
    void convertsUtf8ByteOffsetsToCharIndices() {
        String text = "// テーマ\nx";
        // "// " = 3 bytes, each kana = 3 bytes.
        assertEquals(3, EditorText.byteToCharIndex(text, 3));
        assertEquals(4, EditorText.byteToCharIndex(text, 6));
        assertEquals(text.length(), EditorText.byteToCharIndex(text, 1000));
        assertEquals(0, EditorText.byteToCharIndex(text, 0));
    }
}
