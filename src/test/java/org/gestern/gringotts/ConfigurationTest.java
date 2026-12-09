package org.gestern.gringotts;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigurationTest {

    @BeforeAll
    static void setUp() {
        TestPlugin.install();
    }

    @Test
    void valueTagDefaultsToAuValue() {
        assertEquals("au_value", Configuration.parseSkysongValueTag(null));
        assertEquals("au_value", Configuration.parseSkysongValueTag("  "));
    }

    @Test
    void valueTagIsTrimmedAndLowercased() {
        assertEquals("gold_value", Configuration.parseSkysongValueTag(" Gold_Value "));
    }
}
