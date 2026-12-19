package com.sjm.debatecoach.model;

/** 一条论证漏洞：speaker 为被点评发言的立场（pro / con）。 */
public class Flaw {
    public long id;
    public long sessionId;
    public int turn;
    public String speaker = "";
    public String type = "";
    public String quote = "";
    public String reason = "";
    public String fix = "";
    public long createdAt;

    public Flaw() {
    }

    public Flaw(String speaker, String type, String quote, String reason, String fix) {
        this.speaker = speaker;
        this.type = type;
        this.quote = quote;
        this.reason = reason;
        this.fix = fix;
    }
}