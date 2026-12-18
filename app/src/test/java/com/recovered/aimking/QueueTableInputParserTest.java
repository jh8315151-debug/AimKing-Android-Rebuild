package com.recovered.aimking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;

import org.junit.Test;

public class QueueTableInputParserTest {
    @Test
    public void parsesValidRowsAndPreservesUnlockedState() {
        String input = "London,1000,true" + System.lineSeparator() + "Moscow,5000,false";
        List<QueueSelectionPlanner.TableOption> tables = QueueTableInputParser.parse(input);

        assertEquals(2, tables.size());
        assertEquals("London", tables.get(0).id);
        assertEquals(1000L, tables.get(0).entryCoins);
        assertTrue(tables.get(0).unlocked);
        assertEquals("Moscow", tables.get(1).id);
        assertFalse(tables.get(1).unlocked);
    }

    @Test
    public void ignoresBlankLinesAndTrimsFields() {
        String input = "  London , 1000 , true  " + System.lineSeparator()
                + System.lineSeparator() + "  Moscow, 2000, false ";
        List<QueueSelectionPlanner.TableOption> tables = QueueTableInputParser.parse(input);
        assertEquals(2, tables.size());
        assertEquals("London", tables.get(0).id);
        assertEquals(2000L, tables.get(1).entryCoins);
    }

    @Test
    public void rejectsEmptyMalformedAndDuplicateRows() {
        assertInvalid("");
        assertInvalid("London,1000");
        assertInvalid("London,1000,maybe");
        assertInvalid("London,-1,true");
        assertInvalid("London,1000,true" + System.lineSeparator() + "London,2000,false");
    }

    @Test
    public void rejectsExcessiveTableCount() {
        StringBuilder rows = new StringBuilder();
        for (int i = 1; i <= 31; i++) {
            if (i > 1) rows.append(System.lineSeparator());
            rows.append("Table").append(i).append(",100,true");
        }
        assertInvalid(rows.toString());
    }

    private void assertInvalid(String input) {
        try {
            QueueTableInputParser.parse(input);
            fail("Expected invalid table input to be rejected: " + input);
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
