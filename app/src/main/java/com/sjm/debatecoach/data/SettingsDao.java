package com.sjm.debatecoach.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/** settings 表：key-value 配置（AI 接口、引导标记等）。 */
public class SettingsDao {

    private final DbHelper helper;

    public SettingsDao(Context context) {
        this.helper = new DbHelper(context);
    }

    public String get(String key, String def) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT value FROM settings WHERE key = ?", new String[]{key})) {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
        }
        return def;
    }

    public void put(String key, String value) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("key", key);
        v.put("value", value == null ? "" : value);
        db.insertWithOnConflict("settings", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean getBool(String key, boolean def) {
        String v = get(key, "");
        if (v.isEmpty()) {
            return def;
        }
        return "1".equals(v);
    }

    public void putBool(String key, boolean value) {
        put(key, value ? "1" : "0");
    }
}