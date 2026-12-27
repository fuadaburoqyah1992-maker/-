package com.personal.finance;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.Locale;

public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "finance.db";
    private static final int DB_VERSION = 1;

    public DbHelper(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE accounts (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, type TEXT, amount REAL, note TEXT)");
        db.execSQL("CREATE TABLE assets (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, type TEXT, amount REAL, note TEXT)");
        db.execSQL("CREATE TABLE debts (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, direction TEXT, amount REAL, due TEXT, paid INTEGER DEFAULT 0, note TEXT)");
        db.execSQL("CREATE TABLE expenses (id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT, amount REAL, date TEXT, note TEXT)");
        db.execSQL("CREATE TABLE salary (id INTEGER PRIMARY KEY AUTOINCREMENT, month TEXT, amount REAL, note TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // لا توجد نسخ سابقة بعد
    }

    public long insert(String table, ContentValues cv) {
        return getWritableDatabase().insert(table, null, cv);
    }

    public void delete(String table, long id) {
        getWritableDatabase().delete(table, "id = ?", new String[]{String.valueOf(id)});
    }

    public void exec(String sql, Object[] args) {
        getWritableDatabase().execSQL(sql, args);
    }

    public Cursor query(String table, String orderBy) {
        return getReadableDatabase().query(table, null, null, null, null, null, orderBy);
    }

    public double sum(String sql, String... args) {
        Cursor c = getReadableDatabase().rawQuery(sql, args);
        double value = 0;
        if (c.moveToFirst()) value = c.getDouble(0);
        c.close();
        return value;
    }

    public static String money(double v) {
        return String.format(Locale.ENGLISH, "%,.3f د.أ", v);
    }
}
