package com.sjm.debatecoach.model;

/** 一场辩论（对局）。mode: duel 人机对战 / spar AI 互搏；status: ongoing / done。 */
public class DebateSession {
    public long id;
    public String topic = "";
    public String category = "";
    public String mode = "duel";
    public String userSide = "pro";
    public String level = "standard";
    public String status = "ongoing";
    public long createdAt;
    public long endedAt;
    public int totalScore = -1;
    public String report = "";

    public boolean isSpar() {
        return "spar".equals(mode);
    }

    public boolean isDone() {
        return "done".equals(status);
    }

    /** 用户立场的对立面。 */
    public String aiSide() {
        return "pro".equals(userSide) ? "con" : "pro";
    }
}