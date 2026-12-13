package dev.tatutoriku.flashbackuistudio.theme;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateLibraryTest {
    @Test
    void everyBuiltInTemplateParsesWithoutDiagnostics() {
        for (ThemeTemplate template : TemplateLibrary.builtIns()) {
            ThemeParseResult result = ThemeParser.parse(template.source());
            assertTrue(result.diagnostics().isEmpty(),
                    () -> template.name() + " has diagnostics: " + result.diagnostics());
            assertTrue(template.valid(), template.name());
        }
    }

    @Test
    void builtInIdsAreUnique() {
        Set<String> ids = new HashSet<>();
        for (ThemeTemplate template : TemplateLibrary.builtIns()) {
            assertTrue(ids.add(template.id()), "duplicate id " + template.id());
        }
    }

    @Test
    void proEditorIsTheDefaultBuiltInTemplate() {
        assertEquals("builtin:pro_editor", TemplateLibrary.defaultTemplate().id());
        assertTrue(TemplateLibrary.defaultTemplate().valid());
    }

    @Test
    void sanitizeStripsCharactersWindowsRejects() {
        assertEquals("My Theme", TemplateLibrary.sanitize("  My :/Theme?*  "));
        assertEquals("dots", TemplateLibrary.sanitize("dots..."));
    }

    @Test
    void sanitizePreservesJapaneseTemplateNames() {
        assertEquals("日本語のテンプレート", TemplateLibrary.sanitize("  日本語のテンプレート  "));
    }
}
