package it.itsincom.service.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ByteRangeTest {
    @Test
    void parsesExplicitRange() {
        ByteRange range = ByteRange.parse("bytes=10-19", 100).orElseThrow();

        assertEquals(10, range.start());
        assertEquals(19, range.end());
        assertEquals(10, range.length());
    }

    @Test
    void parsesOpenEndedRange() {
        ByteRange range = ByteRange.parse("bytes=90-", 100).orElseThrow();

        assertEquals(90, range.start());
        assertEquals(99, range.end());
    }

    @Test
    void parsesSuffixRange() {
        ByteRange range = ByteRange.parse("bytes=-10", 100).orElseThrow();

        assertEquals(90, range.start());
        assertEquals(99, range.end());
    }

    @Test
    void clampsEndToFileSize() {
        ByteRange range = ByteRange.parse("bytes=90-200", 100).orElseThrow();

        assertEquals(90, range.start());
        assertEquals(99, range.end());
    }

    @Test
    void clampsExtremelyLargeRangeValuesToFileSize() {
        ByteRange explicit = ByteRange.parse("bytes=0-999999999999999999999999", 100).orElseThrow();
        ByteRange suffix = ByteRange.parse("bytes=-999999999999999999999999", 100).orElseThrow();

        assertEquals(new ByteRange(0, 99), explicit);
        assertEquals(new ByteRange(0, 99), suffix);
    }

    @Test
    void rejectsUnsatisfiableAndMultipleRanges() {
        assertFalse(ByteRange.parse("bytes=100-", 100).isPresent());
        assertFalse(ByteRange.parse("bytes=20-10", 100).isPresent());
        assertFalse(ByteRange.parse("bytes=0-10,20-30", 100).isPresent());
        assertFalse(ByteRange.parse("bytes=-0", 100).isPresent());
    }

    @Test
    void acceptsCaseInsensitiveRangeUnit() {
        assertTrue(ByteRange.parse("Bytes=0-0", 100).isPresent());
    }
}
