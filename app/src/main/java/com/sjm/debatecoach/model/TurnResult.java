package com.sjm.debatecoach.model;

import java.util.ArrayList;
import java.util.List;

/** 模型一轮输出的结构化结果：对面立场的发言 + 对上一段发言的漏洞点评 + 一句教练提示。 */
public class TurnResult {
    public String reply = "";
    public List<Flaw> flaws = new ArrayList<>();
    public String tip = "";
}