package com.sjm.debatecoach.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Flaw;
import com.sjm.debatecoach.model.Message;
import com.sjm.debatecoach.model.Phallacy;
import com.sjm.debatecoach.model.Topic;

import java.util.ArrayList;
import java.util.List;

/** 辩题库、对局、发言、漏洞、谬误手册的统一读写入口（手写 SQLite，无 ORM）。 */
public class CoachDao {

    private final DbHelper helper;

    public CoachDao(Context context) {
        this.helper = new DbHelper(context);
    }

    // ---------------- 辩题 ----------------

    public List<Topic> topics(String category) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Topic> list = new ArrayList<>();
        Cursor c;
        if (category == null || category.isEmpty() || "全部".equals(category)) {
            c = db.rawQuery("SELECT id,title,category,hint,builtin,created_at FROM topics ORDER BY builtin DESC, id ASC", null);
        } else {
            c = db.rawQuery("SELECT id,title,category,hint,builtin,created_at FROM topics WHERE category = ? ORDER BY builtin DESC, id ASC", new String[]{category});
        }
        try (Cursor cur = c) {
            while (cur.moveToNext()) {
                list.add(readTopic(cur));
            }
        }
        return list;
    }

    public List<Topic> searchTopics(String kw) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Topic> list = new ArrayList<>();
        String like = "%" + kw + "%";
        try (Cursor cur = db.rawQuery(
                "SELECT id,title,category,hint,builtin,created_at FROM topics WHERE title LIKE ? OR hint LIKE ? OR category LIKE ? ORDER BY builtin DESC, id ASC",
                new String[]{like, like, like})) {
            while (cur.moveToNext()) {
                list.add(readTopic(cur));
            }
        }
        return list;
    }

    public boolean topicExists(String title) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM topics WHERE title = ?", new String[]{title})) {
            return c.moveToFirst() && c.getInt(0) > 0;
        }
    }

    public long addTopic(String title, String category, String hint) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("category", category);
        v.put("hint", hint == null ? "" : hint);
        v.put("builtin", 0);
        v.put("created_at", System.currentTimeMillis());
        return db.insert("topics", null, v);
    }

    public void deleteTopic(long id) {
        helper.getWritableDatabase().delete("topics", "id = ? AND builtin = 0", new String[]{String.valueOf(id)});
    }

    public Topic randomTopic() {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id,title,category,hint,builtin,created_at FROM topics ORDER BY RANDOM() LIMIT 1", null)) {
            if (c.moveToFirst()) {
                return readTopic(c);
            }
        }
        return null;
    }

    private Topic readTopic(Cursor c) {
        Topic t = new Topic();
        t.id = c.getLong(0);
        t.title = c.getString(1);
        t.category = c.getString(2);
        t.hint = c.getString(3);
        t.builtin = c.getInt(4) == 1;
        t.createdAt = c.getLong(5);
        return t;
    }

    // ---------------- 对局 ----------------

    public long createSession(DebateSession s) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("topic", s.topic);
        v.put("category", s.category == null ? "" : s.category);
        v.put("mode", s.mode);
        v.put("user_side", s.userSide == null ? "" : s.userSide);
        v.put("level", s.level);
        v.put("status", "ongoing");
        v.put("created_at", s.createdAt == 0 ? System.currentTimeMillis() : s.createdAt);
        v.put("ended_at", 0);
        v.put("total_score", -1);
        v.put("report", "");
        long id = db.insert("sessions", null, v);
        s.id = id;
        return id;
    }

    public DebateSession getSession(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT " + SESSION_COLS + " FROM sessions WHERE id = ?", new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) {
                return readSession(c);
            }
        }
        return null;
    }

    public List<DebateSession> recentSessions(int limit) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<DebateSession> list = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT " + SESSION_COLS + " FROM sessions ORDER BY created_at DESC LIMIT " + Math.max(1, limit), null)) {
            while (c.moveToNext()) {
                list.add(readSession(c));
            }
        }
        return list;
    }

    /** 筛选对局：statusFilter 为空 / done / ongoing；kw 匹配辩题、发言内容或复盘文本。 */
    public List<DebateSession> searchSessions(String kw, String statusFilter) {
        SQLiteDatabase db = helper.getReadableDatabase();
        StringBuilder sql = new StringBuilder("SELECT DISTINCT s.id,s.topic,s.category,s.mode,s.user_side,s.level,s.status,s.created_at,s.ended_at,s.total_score,s.report FROM sessions s ");
        List<String> args = new ArrayList<>();
        if (kw != null && !kw.trim().isEmpty()) {
            sql.append("LEFT JOIN messages m ON m.session_id = s.id WHERE (s.topic LIKE ? OR m.content LIKE ? OR s.report LIKE ?) ");
            String like = "%" + kw.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
            if (statusFilter != null && !statusFilter.isEmpty()) {
                sql.append("AND s.status = ? ");
                args.add(statusFilter);
            }
        } else if (statusFilter != null && !statusFilter.isEmpty()) {
            sql.append("WHERE s.status = ? ");
            args.add(statusFilter);
        }
        sql.append("ORDER BY s.created_at DESC");
        List<DebateSession> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                list.add(readSession(c));
            }
        }
        return list;
    }

    public List<DebateSession> doneSessions() {
        return searchSessions("", "done");
    }

    public void finishSession(long id, String reportJson, int total) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("status", "done");
        v.put("ended_at", System.currentTimeMillis());
        v.put("total_score", total);
        v.put("report", reportJson == null ? "" : reportJson);
        db.update("sessions", v, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteSession(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        String sid = String.valueOf(id);
        db.beginTransaction();
        try {
            db.delete("flaws", "session_id = ?", new String[]{sid});
            db.delete("messages", "session_id = ?", new String[]{sid});
            db.delete("sessions", "id = ?", new String[]{sid});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public int countSessions() {
        return scalar("SELECT COUNT(*) FROM sessions");
    }

    public int countDoneSessions() {
        return scalar("SELECT COUNT(*) FROM sessions WHERE status = 'done'");
    }

    private int scalar(String sql) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private static final String SESSION_COLS =
            "id,topic,category,mode,user_side,level,status,created_at,ended_at,total_score,report";

    private DebateSession readSession(Cursor c) {
        DebateSession s = new DebateSession();
        s.id = c.getLong(0);
        s.topic = c.getString(1);
        s.category = c.getString(2);
        s.mode = c.getString(3);
        s.userSide = c.getString(4);
        s.level = c.getString(5);
        s.status = c.getString(6);
        s.createdAt = c.getLong(7);
        s.endedAt = c.getLong(8);
        s.totalScore = c.getInt(9);
        s.report = c.getString(10);
        return s;
    }

    // ---------------- 发言 ----------------

    public long addMessage(Message m) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("session_id", m.sessionId);
        v.put("turn", m.turn);
        v.put("role", m.role);
        v.put("side", m.side);
        v.put("content", m.content);
        v.put("tip", m.tip == null ? "" : m.tip);
        v.put("created_at", m.createdAt == 0 ? System.currentTimeMillis() : m.createdAt);
        long id = db.insert("messages", null, v);
        m.id = id;
        return id;
    }

    /** 按时间顺序取一场对局的全部发言，并把同轮次的漏洞挂到对应的 AI 发言上。 */
    public List<Message> getMessages(long sessionId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String sid = String.valueOf(sessionId);
        List<Message> list = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT id,session_id,turn,role,side,content,tip,created_at FROM messages WHERE session_id = ? ORDER BY id ASC", new String[]{sid})) {
            while (c.moveToNext()) {
                Message m = new Message();
                m.id = c.getLong(0);
                m.sessionId = c.getLong(1);
                m.turn = c.getInt(2);
                m.role = c.getString(3);
                m.side = c.getString(4);
                m.content = c.getString(5);
                m.tip = c.getString(6);
                m.createdAt = c.getLong(7);
                list.add(m);
            }
        }
        List<Flaw> flaws = getFlaws(sessionId);
        for (Message m : list) {
            if (!m.isAi()) {
                continue;
            }
            for (Flaw f : flaws) {
                if (f.turn == m.turn) {
                    m.flaws.add(f);
                }
            }
        }
        return list;
    }

    public void deleteMessage(long messageId) {
        helper.getWritableDatabase().delete("messages", "id = ?", new String[]{String.valueOf(messageId)});
    }

    public int countMessages(long sessionId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM messages WHERE session_id = ?", new String[]{String.valueOf(sessionId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    // ---------------- 漏洞 ----------------

    public void addFlaws(long sessionId, int turn, List<Flaw> flaws) {
        if (flaws == null || flaws.isEmpty()) {
            return;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            for (Flaw f : flaws) {
                ContentValues v = new ContentValues();
                v.put("session_id", sessionId);
                v.put("turn", turn);
                v.put("speaker", f.speaker);
                v.put("type", f.type);
                v.put("quote", f.quote);
                v.put("reason", f.reason);
                v.put("fix", f.fix);
                v.put("created_at", now);
                db.insert("flaws", null, v);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Flaw> getFlaws(long sessionId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Flaw> list = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT id,session_id,turn,speaker,type,quote,reason,fix,created_at FROM flaws WHERE session_id = ? ORDER BY turn ASC, id ASC",
                new String[]{String.valueOf(sessionId)})) {
            while (c.moveToNext()) {
                Flaw f = new Flaw();
                f.id = c.getLong(0);
                f.sessionId = c.getLong(1);
                f.turn = c.getInt(2);
                f.speaker = c.getString(3);
                f.type = c.getString(4);
                f.quote = c.getString(5);
                f.reason = c.getString(6);
                f.fix = c.getString(7);
                f.createdAt = c.getLong(8);
                list.add(f);
            }
        }
        return list;
    }

    /** 统计所有对局里各类型漏洞出现的次数，按次数降序返回 [type, count]。 */
    public List<String[]> topFlawTypes(int limit) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<String[]> list = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT type, COUNT(*) AS c FROM flaws GROUP BY type ORDER BY c DESC, type ASC LIMIT " + Math.max(1, limit), null)) {
            while (c.moveToNext()) {
                list.add(new String[]{c.getString(0), String.valueOf(c.getInt(1))});
            }
        }
        return list;
    }

    // ---------------- 谬误手册 ----------------

    public List<Phallacy> allPhallacies() {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Phallacy> list = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT id,name,en,definition,example,counter FROM phallacies ORDER BY id ASC", null)) {
            while (c.moveToNext()) {
                list.add(readPhallacy(c));
            }
        }
        return list;
    }

    public List<Phallacy> searchPhallacies(String kw) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Phallacy> list = new ArrayList<>();
        String like = "%" + kw.trim() + "%";
        try (Cursor c = db.rawQuery("SELECT id,name,en,definition,example,counter FROM phallacies WHERE name LIKE ? OR en LIKE ? OR definition LIKE ? OR example LIKE ? ORDER BY id ASC",
                new String[]{like, like, like, like})) {
            while (c.moveToNext()) {
                list.add(readPhallacy(c));
            }
        }
        return list;
    }

    public Phallacy phallacyByName(String name) {
        if (name == null) {
            return null;
        }
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id,name,en,definition,example,counter FROM phallacies WHERE name = ?", new String[]{name.trim()})) {
            if (c.moveToFirst()) {
                return readPhallacy(c);
            }
        }
        return null;
    }

    private Phallacy readPhallacy(Cursor c) {
        Phallacy p = new Phallacy();
        p.id = c.getLong(0);
        p.name = c.getString(1);
        p.en = c.getString(2);
        p.definition = c.getString(3);
        p.example = c.getString(4);
        p.counter = c.getString(5);
        return p;
    }
}