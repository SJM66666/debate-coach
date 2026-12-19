package com.sjm.debatecoach.model;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 复盘报告：总分 + 四个维度 + 亮点 / 改进建议 / 总评，以 JSON 存在 sessions.report。 */
public class Report {
    public int total;
    public int logic;
    public int rebuttal;
    public int evidence;
    public int expression;
    public List<String> strengths = new ArrayList<>();
    public List<String> improvements = new ArrayList<>();
    public String verdict = "";

    public String toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("total", total);
            o.put("logic", logic);
            o.put("rebuttal", rebuttal);
            o.put("evidence", evidence);
            o.put("expression", expression);
            o.put("strengths", new JSONArray(strengths));
            o.put("improvements", new JSONArray(improvements));
            o.put("verdict", verdict == null ? "" : verdict);
        } catch (Exception ignored) {
        }
        return o.toString();
    }

    /** 解析失败返回 null（旧数据或损坏数据时由界面显示占位）。 */
    public static Report fromJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            JSONObject o = new JSONObject(json);
            Report r = new Report();
            r.total = o.optInt("total", 0);
            r.logic = o.optInt("logic", 0);
            r.rebuttal = o.optInt("rebuttal", 0);
            r.evidence = o.optInt("evidence", 0);
            r.expression = o.optInt("expression", 0);
            r.verdict = o.optString("verdict", "");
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
            return r;
        } catch (Exception e) {
            return null;
        }
    }
}