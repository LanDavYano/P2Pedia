package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.UUID;
import static org.junit.Assert.*;

/** Uses its own disposable database; never opens the application's directory file. */
@RunWith(AndroidJUnit4.class)
public class DirectoryDatabaseTest {
    private Context context;
    private String name;
    private DirectoryDatabase database;

    @Before public void setup() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        name = "directory-test-" + UUID.randomUUID() + ".db";
        database = new DirectoryDatabase(context, name);
    }

    @After public void cleanup() {
        database.close();
        context.deleteDatabase(name);
    }

    @Test public void seedsPersistWithoutReinsertionAndPreserveChanges() {
        assertEquals(6, database.getAllTerminals().size());
        assertEquals(5, database.getAllAgencies().size());
        assertNull(database.getTerminalById("terminal_pitx").getLatitude());
        assertTrue(database.updateTerminal(new Terminal("terminal_pitx", "Edited PITX", "Test address", 14.5, 121.0)));
        assertTrue(database.deleteAgency("agency_ube"));
        database.close();
        database = new DirectoryDatabase(context, name);
        assertEquals(6, database.getAllTerminals().size());
        assertEquals(4, database.getAllAgencies().size());
        assertEquals("Edited PITX", database.getTerminalById("terminal_pitx").getName());
        assertEquals(Double.valueOf(14.5), database.getTerminalById("terminal_pitx").getLatitude());
    }

    @Test public void crudSupportsNullsAndLiteralSearch() {
        database.insertTerminal(new Terminal("test_terminal", "Test 100%_ Terminal", null, null, null));
        database.insertAgency(new Agency("test_agency", "Test O'Brien Operator", "123", "https://example.com"));
        assertEquals(1, database.searchTerminals("%_").size());
        assertEquals(1, database.searchAgencies("o'brien").size());
        assertTrue(database.searchAgencies("' OR 1=1 --").isEmpty());
        assertTrue(database.updateAgency(new Agency("test_agency", "Renamed", null, null)));
        assertNull(database.getAgencyById("test_agency").getPhone());
        assertFalse(database.updateAgency(new Agency("missing", "Missing", null, null)));
        assertTrue(database.deleteTerminal("test_terminal"));
        assertFalse(database.deleteTerminal("test_terminal"));
        assertTrue(database.deleteAgency("test_agency"));
        assertNull(database.getTerminalById("test_terminal"));
        assertNull(database.getAgencyById("test_agency"));
    }

    @Test public void duplicateIdDoesNotOverwriteSeed() {
        String original = database.getAgencyById("agency_rrcg").getName();
        try {
            database.insertAgency(new Agency("agency_rrcg", "Replacement", null, null));
            fail("Duplicate primary key must be rejected");
        } catch (SQLiteConstraintException expected) {
            assertEquals(original, database.getAgencyById("agency_rrcg").getName());
        }
    }
}
