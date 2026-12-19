package com.sjm.debatecoach.util;

import com.sjm.debatecoach.model.Flaw;
import com.sjm.debatecoach.model.Message;
import com.sjm.debatecoach.model.Report;
import com.sjm.debatecoach.model.TurnResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;

/**
 * 「Mumu辩论教练」的提示词与结果解析：把一场辩论的上下文组织成一段清晰的任务说明，
 * 要求模型只输出约定格式的 JSON，再由这里拆成 TurnResult / Report。
 */
public final class CoachAi {

    /** 允许的漏洞类型，与谬误手册的词条一一对应，防止模型自造术语。 */
    public static final String FLAW_TYPES =
            "以偏概全、循环论证、滑坡谬误、稻草人、诉诸权威、诉诸大众、人身攻击、虚假两难、错误类比、因果混淆、偷换概念、诉诸情感、幸存者偏差、无凭断言、数据误用、断章取义";

    private CoachAi() {
    }

    public static String sideLabel(String side) {
        return "pro".equals(side) ? "正方" : "反方";
    }

    public static String sideStance(String side, String topic) {
        return "pro".equals(side) ? "正方，支持「" + topic + "」" : "反方，反对「" + topic + "」";
    }

    public static String levelDesc(String level) {
        if ("easy".equals(level)) {
            return "对手强度：入门。语气温和、点到为止，多用贴近生活的例子，先肯定用户说得好的地方再指出问题。";
        }
        if ("hard".equals(level)) {
            return "对手强度：硬核。像决赛评委一样严格，抓住每一处逻辑跳跃穷追猛打，语言犀利、节奏紧凑。";
        }
        return "对手强度：标准。正常比赛强度，反驳直接、有锋芒，同时保持礼貌。";
    }

    /** 把历史发言拼成纯文本对话记录，只保留最近 maxTurns 轮。 */
    public static String transcript(List<Message> history, int maxTurns) {
        StringBuilder sb = new StringBuilder();
        int start = Math.max(0, history.size() - maxTurns * 2);
        for (int i = start; i < history.size(); i++) {
            Message m = history.get(i);
            String who = m.isAi() ? "AI教练" : "用户";
            sb.append("第").append(m.turn).append("轮 ").append(who)
                    .append("（").append(sideLabel(m.side)).append("）：").append(m.content.trim()).append("\n");
        }
        return sb.toString();
    }

    // ---------------- 人机对战：一轮回应 ----------------

    public static TurnResult duelTurn(RemoteAi.Config cfg, String topic, String userSide, String level,
                                      List<Message> history, String userText) throws Exception {
        String aiSide = "pro".equals(userSide) ? "con" : "pro";
        String system = "你是「Mumu辩论教练」，一位带过校辩论队、做过华语辩论赛评委的教练。你正在和用户进行一对一辩论实战训练。\n"
                + "本场信息：\n"
                + "- 辩题：" + topic + "\n"
                + "- 用户立场：" + sideStance(userSide, topic) + "\n"
                + "- 你的立场：" + sideStance(aiSide, topic) + "（与用户对立）\n"
                + "- " + levelDesc(level) + "\n\n"
                + "你的任务（每次都必须全部完成）：\n"
                + "1. reply：站在你的立场（" + sideLabel(aiSide) + "），针对用户最新一段发言做出回应或反驳。先直接亮明观点或回击，再给理由或例子；犀利、礼貌、有逻辑；不超过 120 字；不要复述用户原话。\n"
                + "2. flaws：以教练身份指出用户这段发言里的论证漏洞，0 到 3 条，论证扎实就返回空数组 []，不要硬凑。"
                + "type 只能从这些词里选一个：" + FLAW_TYPES + "；quote 引用用户原话里最有问题的一段（不超过 25 字）；"
                + "reason 一句话说明为什么算漏洞（不超过 40 字）；fix 一句话说明怎么改（不超过 40 字）。\n"
                + "3. tip：一句给用户的下一步建议（不超过 30 字）。\n\n"
                + "只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释文字。格式：\n"
                + "{\"reply\":\"...\",\"flaws\":[{\"type\":\"...\",\"quote\":\"...\",\"reason\":\"...\",\"fix\":\"...\"}],\"tip\":\"...\"}";

        StringBuilder user = new StringBuilder();
        if (history != null && history.size() > 1) {
            user.append("【本场对话记录】\n").append(transcript(history, 5));
        }
        user.append("【用户本轮发言】\n").append(userText).append("\n\n请以「").append(sideLabel(aiSide))
                .append("」立场回应用户，并以教练身份点评这段发言的漏洞。");

        String content = RemoteAi.chat(cfg, system, user.toString(), RemoteAi.readTimeout(), 0.8);
        return parseTurn(content, userSide);
    }

    // ---------------- AI 互搏：AI 轮流扮演正反方 ----------------

    public static TurnResult sparTurn(RemoteAi.Config cfg, String topic, String level,
                                      List<Message> history, String side) throws Exception {
        String other = "pro".equals(side) ? "con" : "pro";
        boolean opening = history == null || history.isEmpty();
        String system = "你是「Mumu辩论教练」，也是一位一流辩手。现在进行一场 AI 互搏表演赛：由你一个人轮流扮演正方和反方，用户是观战学习者。\n"
                + "辩题：" + topic + "\n"
                + "- 本轮你扮演：" + sideStance(side, topic) + "\n"
                + "- 对手立场：" + sideStance(other, topic) + "\n"
                + "- " + levelDesc(level) + "\n\n"
                + "你的任务（每次都必须全部完成）：\n"
                + "1. reply：" + (opening
                ? "这是开篇立论。以" + sideLabel(side) + "立场亮出 2 个核心论点，每个论点配一条理由或例子，条理清楚，不超过 110 字。"
                : "以" + sideLabel(side) + "立场正面回应并反驳对方上一轮发言，指出其问题，再巩固或补充自己的论点，不超过 110 字。")
                + "\n"
                + "2. flaws：以教练身份指出对方上一轮发言的论证漏洞，0 到 2 条；" + (opening ? "还没有对手发言，返回空数组 []。" : "type 只能从这些词里选一个：" + FLAW_TYPES + "；quote 引用对方原话（不超过 25 字）；reason 一句话说明（不超过 40 字）；fix 一句话给出更好的说法（不超过 40 字）。")
                + "\n3. tip：一句给观战者的看点提示（这一轮双方在争什么），不超过 30 字。\n\n"
                + "只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释文字。格式：\n"
                + "{\"reply\":\"...\",\"flaws\":[{\"type\":\"...\",\"quote\":\"...\",\"reason\":\"...\",\"fix\":\"...\"}],\"tip\":\"...\"}";

        StringBuilder user = new StringBuilder();
        if (!opening) {
            user.append("【本场对话记录】\n").append(transcript(history, 6)).append("\n");
        }
        user.append("本轮请你扮演「").append(sideLabel(side)).append("」发言。");
        String content = RemoteAi.chat(cfg, system, user.toString(), RemoteAi.readTimeout(), 0.8);
        return parseTurn(content, other);
    }

    // ---------------- 复盘：整场评分 ----------------

    public static Report review(RemoteAi.Config cfg, String topic, String mode, String userSide,
                                String level, List<Message> history) throws Exception {
        boolean spar = "spar".equals(mode);
        String system;
        if (spar) {
            system = "你是「Mumu辩论教练」兼辩论赛评委。这是一场 AI 互搏演练（AI 轮换扮演正方和反方），用户是观战学习者。请根据整场辩论记录写一份复盘。\n"
                    + "评分维度（各 0—100 的整数）：logic 逻辑严谨、rebuttal 反驳质量、evidence 论据支撑、expression 表达清晰，针对双方整体表现。\n"
                    + "total：logic 30% + rebuttal 30% + evidence 20% + expression 20%，四舍五入取整。\n"
                    + "strengths：2 到 3 条双方做得好的地方，引用具体发言。\n"
                    + "improvements：2 到 3 条值得用户借鉴的攻防要点（如果用户上场，可以怎么学、怎么破）。\n"
                    + "verdict：一句总评，不超过 40 字。\n"
                    + "只输出一个 JSON 对象，不要 Markdown 代码块或解释文字。格式：{\"total\":0,\"logic\":0,\"rebuttal\":0,\"evidence\":0,\"expression\":0,\"strengths\":[\"...\"],\"improvements\":[\"...\"],\"verdict\":\"...\"}";
        } else {
            String aiSide = "pro".equals(userSide) ? "con" : "pro";
            system = "你是「Mumu辩论教练」兼辩论赛评委。请根据整场辩论记录，给用户写一份复盘报告。\n"
                    + "本场信息：辩题「" + topic + "」；用户立场：" + sideStance(userSide, topic) + "；你的立场：" + sideStance(aiSide, topic) + "；" + levelDesc(level) + "\n"
                    + "评分维度（各 0—100 的整数）：\n"
                    + "- logic 逻辑严谨：论点是否清晰、推理是否连贯、有没有漏洞\n"
                    + "- rebuttal 反驳质量：是否正面回应对手论点、是否击中要害\n"
                    + "- evidence 论据支撑：例子、数据、事实是否具体可信\n"
                    + "- expression 表达清晰：语言是否简洁有条理\n"
                    + "total：logic 30% + rebuttal 30% + evidence 20% + expression 20%，四舍五入取整。\n"
                    + "strengths：2 到 3 条具体亮点，引用用户某一轮的原话或观点。\n"
                    + "improvements：2 到 3 条具体可执行的改进建议，指出第几轮并给出示范说法。\n"
                    + "verdict：一句总评，不超过 40 字。\n"
                    + "只输出一个 JSON 对象，不要 Markdown 代码块或解释文字。格式：{\"total\":0,\"logic\":0,\"rebuttal\":0,\"evidence\":0,\"expression\":0,\"strengths\":[\"...\"],\"improvements\":[\"...\"],\"verdict\":\"...\"}";
        }
        String user = "【辩题】" + topic + "\n【整场对话记录】\n" + transcript(history, 40);
        String content = RemoteAi.chat(cfg, system, user, RemoteAi.readTimeoutReport(), 0.3);
        return parseReport(content);
    }

    // ---------------- 解析 ----------------

    private static JSONObject extractObject(String content) throws Exception {
        String s = content.trim();
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IOException("模型返回的格式不对（没有 JSON），请重试");
        }
        return new JSONObject(s.substring(start, end + 1));
    }

    public static TurnResult parseTurn(String content, String speakerSide) throws Exception {
        JSONObject o = extractObject(content);
        TurnResult r = new TurnResult();
        r.reply = o.optString("reply", "").trim();
        if (r.reply.isEmpty()) {
            throw new IOException("模型没有给出回应内容，请重试");
        }
        r.tip = o.optString("tip", "").trim();
        JSONArray arr = o.optJSONArray("flaws");
        if (arr != null) {
            for (int i = 0; i < arr.length() && r.flaws.size() < 3; i++) {
                JSONObject f = arr.optJSONObject(i);
                if (f == null) {
                    continue;
                }
                String type = f.optString("type", "").trim();
                if (type.isEmpty()) {
                    type = "无凭断言";
                }
                String quote = f.optString("quote", "").trim();
                String reason = f.optString("reason", "").trim();
                String fix = f.optString("fix", "").trim();
                if (reason.isEmpty() && fix.isEmpty()) {
                    continue;
                }
                r.flaws.add(new Flaw(speakerSide, type, quote, reason, fix));
            }
        }
        return r;
    }

    public static Report parseReport(String content) throws Exception {
        JSONObject o = extractObject(content);
        Report r = new Report();
        r.logic = clamp(o.optInt("logic", 0));
        r.rebuttal = clamp(o.optInt("rebuttal", 0));
        r.evidence = clamp(o.optInt("evidence", 0));
        r.expression = clamp(o.optInt("expression", 0));
        r.total = clamp(o.optInt("total", (int) Math.round(r.logic * 0.3 + r.rebuttal * 0.3 + r.evidence * 0.2 + r.expression * 0.2)));
        r.verdict = o.optString("verdict", "").trim();
        JSONArray s = o.optJSONArray("strengths");
        if (s != null) {
            for (int i = 0; i < s.length(); i++) {
                String v = s.optString(i, "").trim();
                if (!v.isEmpty()) {
                    r.strengths.add(v);
                }
            }
        }
        JSONArray m = o.optJSONArray("improvements");
        if (m != null) {
            for (int i = 0; i < m.length(); i++) {
                String v = m.optString(i, "").trim();
                if (!v.isEmpty()) {
                    r.improvements.add(v);
                }
            }
        }
        if (r.total <= 0) {
            r.total = clamp((int) Math.round(r.logic * 0.3 + r.rebuttal * 0.3 + r.evidence * 0.2 + r.expression * 0.2));
        }
        return r;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}