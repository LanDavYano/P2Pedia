package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.annotation.WorkerThread;
import java.util.ArrayList;
import java.util.List;

/**
 * Local terminal/operator directory. Call database methods on a background executor.
 * Uses a separate file from future user/route storage; stable text IDs can be referenced
 * by the route model. No route ownership or terminal-agency relationships are assumed.
 * Seed names come from the existing app, not a live or verified service directory.
 */
public final class DirectoryDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "p2pedia_directory.db";
    private static final int DATABASE_VERSION = 1;
    private static volatile DirectoryDatabase instance;
    private static final String[] TERMINAL_COLUMNS = {"id", "name", "address", "latitude", "longitude"};
    private static final String[] AGENCY_COLUMNS = {"id", "name", "phone", "website"};

    public static DirectoryDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (DirectoryDatabase.class) {
                if (instance == null) instance = new DirectoryDatabase(context, DATABASE_NAME);
            }
        }
        return instance;
    }

    // Package-private for isolated tests. Passing null creates an in-memory database.
    DirectoryDatabase(Context context, String databaseName) {
        super(context.getApplicationContext(), databaseName, null, DATABASE_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE terminals (id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id)) > 0), "
                + "name TEXT NOT NULL CHECK(length(trim(name)) > 0), address TEXT, latitude REAL, longitude REAL, "
                + "CHECK((latitude IS NULL AND longitude IS NULL) OR "
                + "(latitude IS NOT NULL AND longitude IS NOT NULL AND latitude BETWEEN -90 AND 90 "
                + "AND longitude BETWEEN -180 AND 180)))");
        db.execSQL("CREATE TABLE agencies (id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id)) > 0), "
                + "name TEXT NOT NULL CHECK(length(trim(name)) > 0), phone TEXT, website TEXT)");
        db.execSQL("CREATE INDEX terminal_name_index ON terminals(name COLLATE NOCASE)");
        db.execSQL("CREATE INDEX agency_name_index ON agencies(name COLLATE NOCASE)");
        // SQLiteOpenHelper runs onCreate in a transaction. Seeds are inserted only once.
        String[][] terminals = {
                {"terminal_pitx", "Parañaque Integrated Terminal Exchange (PITX)"},
                {"terminal_one_ayala", "One Ayala"},
                {"terminal_trinoma", "TriNoma"},
                {"terminal_araneta_cubao", "Araneta City Bus Port (Cubao)"},
                {"terminal_sm_north", "SM North EDSA Bus Terminal"}
        };
        for (String[] row : terminals) {
            db.insertOrThrow("terminals", null, terminalValues(new Terminal(row[0], row[1], null, null, null)));
        }
        String[][] agencies = {
                {"agency_rrcg", "RRCG Transport"},
                {"agency_ube", "UBE Express"},
                {"agency_genesis", "Genesis Transport Service Inc."},
                {"agency_precious_grace", "Precious Grace Transport"},
                {"agency_metroexpress", "MetroExpress Connect"},
                {"agency_san_agustin", "San Agustin Transport"},
                {"agency_tas_trans", "TAS Trans"},
                {"agency_jac_liner", "Jac Liner"},
                {"agency_dltbco", "DLTBCo"}
        };
        for (String[] row : agencies) {
            db.insertOrThrow("agencies", null, agencyValues(new Agency(row[0], row[1], null, null)));
        }
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add explicit ALTER TABLE/data migrations when raising DATABASE_VERSION.
        // Fail safely instead of dropping tables and losing locally edited records.
        throw new IllegalStateException("Missing directory migration from " + oldVersion + " to " + newVersion);
    }

    @WorkerThread public List<Terminal> getAllTerminals() { return queryTerminals(null, null); }
    @WorkerThread public List<Agency> getAllAgencies() { return queryAgencies(null, null); }

    /** Returns null when the ID is absent. */
    @WorkerThread public Terminal getTerminalById(String id) {
        List<Terminal> rows = queryTerminals("id = ?", new String[]{Terminal.requireText(id, "id")});
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Returns null when the ID is absent. */
    @WorkerThread public Agency getAgencyById(String id) {
        List<Agency> rows = queryAgencies("id = ?", new String[]{Terminal.requireText(id, "id")});
        return rows.isEmpty() ? null : rows.get(0);
    }

    @WorkerThread public List<Terminal> searchTerminals(String query) {
        return queryTerminals("name LIKE ? ESCAPE '\\'", new String[]{searchPattern(query)});
    }

    @WorkerThread public List<Agency> searchAgencies(String query) {
        return queryAgencies("name LIKE ? ESCAPE '\\'", new String[]{searchPattern(query)});
    }

    // Duplicate IDs throw SQLiteConstraintException rather than replacing existing records.
    @WorkerThread public void insertTerminal(Terminal terminal) {
        getWritableDatabase().insertOrThrow("terminals", null, terminalValues(terminal));
    }
    @WorkerThread public void insertAgency(Agency agency) {
        getWritableDatabase().insertOrThrow("agencies", null, agencyValues(agency));
    }
    @WorkerThread public boolean updateTerminal(Terminal terminal) {
        ContentValues values = terminalValues(terminal);
        values.remove("id");
        return getWritableDatabase().update("terminals", values, "id = ?", new String[]{terminal.getId()}) == 1;
    }
    @WorkerThread public boolean updateAgency(Agency agency) {
        ContentValues values = agencyValues(agency);
        values.remove("id");
        return getWritableDatabase().update("agencies", values, "id = ?", new String[]{agency.getId()}) == 1;
    }
    @WorkerThread public boolean deleteTerminal(String id) {
        return getWritableDatabase().delete("terminals", "id = ?", new String[]{Terminal.requireText(id, "id")}) == 1;
    }
    @WorkerThread public boolean deleteAgency(String id) {
        return getWritableDatabase().delete("agencies", "id = ?", new String[]{Terminal.requireText(id, "id")}) == 1;
    }

    private List<Terminal> queryTerminals(String selection, String[] args) {
        List<Terminal> rows = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("terminals", TERMINAL_COLUMNS, selection, args,
                null, null, "name COLLATE NOCASE, id")) {
            while (cursor.moveToNext()) rows.add(new Terminal(cursor.getString(0), cursor.getString(1),
                    cursor.getString(2), cursor.isNull(3) ? null : cursor.getDouble(3),
                    cursor.isNull(4) ? null : cursor.getDouble(4)));
        }
        return rows;
    }

    private List<Agency> queryAgencies(String selection, String[] args) {
        List<Agency> rows = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("agencies", AGENCY_COLUMNS, selection, args,
                null, null, "name COLLATE NOCASE, id")) {
            while (cursor.moveToNext()) rows.add(new Agency(cursor.getString(0), cursor.getString(1),
                    cursor.getString(2), cursor.getString(3)));
        }
        return rows;
    }

    private static ContentValues terminalValues(Terminal terminal) {
        ContentValues values = new ContentValues();
        values.put("id", terminal.getId());
        values.put("name", terminal.getName());
        values.put("address", terminal.getAddress());
        values.put("latitude", terminal.getLatitude());
        values.put("longitude", terminal.getLongitude());
        return values;
    }

    private static ContentValues agencyValues(Agency agency) {
        ContentValues values = new ContentValues();
        values.put("id", agency.getId());
        values.put("name", agency.getName());
        values.put("phone", agency.getPhone());
        values.put("website", agency.getWebsite());
        return values;
    }

    private static String searchPattern(String query) {
        if (query == null) throw new IllegalArgumentException("query is required");
        return "%" + query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
