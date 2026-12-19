package com.sjm.debatecoach.model;

/** 辩题：内置题库或用户自定义。 */
public class Topic {
    public long id;
    public String title = "";
    public String category = "校园";
    public String hint = "";
    public boolean builtin;
    public long createdAt;
}