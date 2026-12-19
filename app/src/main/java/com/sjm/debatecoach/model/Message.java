package com.sjm.debatecoach.model;

import java.util.ArrayList;
import java.util.List;

/** 一条发言。role: user / ai；side: pro / con；tip 为 AI 本轮附带的教练提示。 */
public class Message {
    public long id;
    public long sessionId;
    public int turn;
    public String role = "user";
    public String side = "pro";
    public String content = "";
    public String tip = "";
    public long createdAt;
    public List<Flaw> flaws = new ArrayList<>();

    public boolean isAi() {
        return "ai".equals(role);
    }
}