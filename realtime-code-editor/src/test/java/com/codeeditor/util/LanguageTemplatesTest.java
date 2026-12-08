package com.codeeditor.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LanguageTemplatesTest {

    @Test
    void normalizesLanguagesProperly() {
        assertEquals("cpp", LanguageTemplates.normalize("C++"));
        assertEquals("java", LanguageTemplates.normalize(" JAVA "));
        assertEquals("javascript", LanguageTemplates.normalize(null));
        assertEquals("javascript", LanguageTemplates.normalize("unknown"));
    }

    @Test
    void generatesUniqueAlphanumericRoomIds() {
        String id1 = IdGenerator.generateRoomId(8);
        String id2 = IdGenerator.generateRoomId(8);
        assertEquals(8, id1.length());
        assertTrue(id1.matches("^[A-Za-z0-9]{8}$"));
        assertNotEquals(id1, id2);
    }
}
