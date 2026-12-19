package com.sjm.debatecoach.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.sjm.debatecoach.data.SettingsDao;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 在线大模型接入：任何 OpenAI 兼容的 /chat/completions 接口都能用。
 * AI 功能（反驳、漏洞点评、复盘）必须联网；断网由调用方提示用户。
 */
public final class RemoteAi {

    public static final String DEFAULT_BASE = "https://dashscope.aliyuncs.com/compatible-mode/v1";
    public static final String DEFAULT_MODEL = "qwen-plus";

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 60000;
    private static final int READ_TIMEOUT_REPORT_MS = 90000;
    private static final int READ_TIMEOUT_TEST_MS = 20000;
    private static final int MAX_ATTEMPTS = 2;

    private static final String KEY_BASE = "ai_base";
    private static final String KEY_MODEL = "ai_model";
    private static final String KEY_KEY = "ai_key";

    /** 常用 OpenAI 兼容服务：国内可直接访问的放前面。 */
    public static final Preset[] PRESETS = new Preset[]{
            new Preset("阿里百炼·通义", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
            new Preset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
            new Preset("智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
            new Preset("Kimi", "https://api.moonshot.cn/v1", "moonshot-v1-8k"),
            new Preset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini")
    };

    /** 一组预设的服务信息。 */
    public static class Preset {
        public final String name;
        public final String base;
        public final String model;

        Preset(String name, String base, String model) {
            this.name = name;
            this.base = base;
            this.model = model;
        }
    }

    /** 配置仅在内存里流转，落盘只在用户点保存时发生。 */
    public static class Config {
        public String baseUrl = "";
        public String apiKey = "";
        public String model = "";

        public boolean ready() {
            return !isBlank(baseUrl) && !isBlank(apiKey) && !isBlank(model);
        }
    }

    private RemoteAi() {
    }

    // ---------------- 网络与配置 ----------------

    /** 当前是否有可用的数据网络（WLAN 或移动数据）。 */
    public static boolean online(Context context) {
        if (context == null) {
            return false;
        }
        ConnectivityManager cm = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network network = cm.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED);
    }

    public static Config load(Context context) {
        SettingsDao dao = new SettingsDao(context);
        Config c = new Config();
        c.baseUrl = dao.get(KEY_BASE, "");
        c.model = dao.get(KEY_MODEL, "");
        c.apiKey = dao.get(KEY_KEY, "");
        return c;
    }

    public static void save(Context context, Config c) {
        SettingsDao dao = new SettingsDao(context);
        dao.put(KEY_BASE, trimToEmpty(c.baseUrl));
        dao.put(KEY_MODEL, trimToEmpty(c.model));
        dao.put(KEY_KEY, trimToEmpty(c.apiKey));
    }

    public static void clear(Context context) {
        SettingsDao dao = new SettingsDao(context);
        dao.put(KEY_BASE, "");
        dao.put(KEY_MODEL, "");
        dao.put(KEY_KEY, "");
    }

    // ---------------- 通用对话 ----------------

    /** 一轮对话请求，返回模型输出的纯文本（可能带 Markdown 包裹，由上层解析）。 */
    public static String chat(Config cfg, String system, String user, int readTimeoutMs, double temperature)
            throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("model", cfg.model);
        payload.put("temperature", temperature);
        JSONArray messages = new JSONArray();
        messages.put(new JSONObject().put("role", "system").put("content", system));
        messages.put(new JSONObject().put("role", "user").put("content", user));
        payload.put("messages", messages);

        String body = post(cfg, chatUrl(cfg), payload.toString(), readTimeoutMs, MAX_ATTEMPTS);
        JSONObject root = new JSONObject(body);
        JSONArray choices = root.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            throw new IOException("模型没有返回内容");
        }
        JSONObject message = choices.getJSONObject(0).optJSONObject("message");
        if (message == null) {
            throw new IOException("模型没有返回内容");
        }
        String content = message.optString("content", "");
        if (isBlank(content)) {
            throw new IOException("模型返回了空内容");
        }
        return content;
    }

    public static int readTimeout() {
        return READ_TIMEOUT_MS;
    }

    public static int readTimeoutReport() {
        return READ_TIMEOUT_REPORT_MS;
    }

    /** 用一句最短的请求验证地址、模型名和 Key 是否可用，返回耗时毫秒；失败抛异常。 */
    public static long test(Config cfg) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("model", cfg.model);
        payload.put("temperature", 0);
        payload.put("max_tokens", 8);
        JSONArray messages = new JSONArray();
        messages.put(new JSONObject().put("role", "user").put("content", "只回复两个字：正常"));
        payload.put("messages", messages);
        long start = System.currentTimeMillis();
        post(cfg, chatUrl(cfg), payload.toString(), READ_TIMEOUT_TEST_MS, 1);
        return System.currentTimeMillis() - start;
    }

    // ---------------- HTTP ----------------

    private static String chatUrl(Config cfg) {
        String base = cfg.baseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base + "/chat/completions";
    }

    /** 网络层抖动时自动重试一次；HTTP 4xx/5xx 不重试，直接报原因。 */
    private static String post(Config cfg, String url, String json, int readTimeoutMs, int maxAttempts)
            throws Exception {
        IOException last = null;
        int attempts = Math.max(1, maxAttempts);
        for (int i = 1; i <= attempts; i++) {
            try {
                return postOnce(cfg, url, json, readTimeoutMs);
            } catch (Retryable e) {
                last = e.detail;
                if (i < attempts) {
                    try {
                        Thread.sleep(1200L);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
        throw last == null ? new IOException("请求失败") : last;
    }

    private static class Retryable extends Exception {
        final IOException detail;

        Retryable(IOException detail) {
            this.detail = detail;
        }
    }

    private static String postOnce(Config cfg, String url, String json, int readTimeoutMs) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(readTimeoutMs);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Authorization", "Bearer " + cfg.apiKey.trim());

            try {
                conn.connect();
            } catch (java.net.SocketTimeoutException e) {
                throw new Retryable(new IOException("连接接口地址超时（" + (CONNECT_TIMEOUT_MS / 1000)
                        + " 秒）。国内网络通常连不上 api.openai.com，请在「AI 设置」换成国内可访问的服务"));
            } catch (java.net.UnknownHostException e) {
                throw new Retryable(new IOException("域名解析失败，请检查接口地址是否写对、网络是否正常"));
            } catch (java.net.ConnectException e) {
                throw new Retryable(new IOException("连不上服务器，请检查接口地址是否正确"));
            }

            byte[] data = json.getBytes(StandardCharsets.UTF_8);
            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(data);
                os.flush();
            }

            int code;
            try {
                code = conn.getResponseCode();
            } catch (java.net.SocketTimeoutException e) {
                throw new Retryable(new IOException("模型响应超时（" + (readTimeoutMs / 1000)
                        + " 秒）。网络较慢或模型在排队，可以重试，或换一个更快的模型"));
            }
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String body;
            try {
                body = is == null ? "" : readAll(is);
            } catch (java.net.SocketTimeoutException e) {
                throw new Retryable(new IOException("读取返回内容超时（" + (readTimeoutMs / 1000) + " 秒），请重试"));
            }

            if (code == 401 || code == 403) {
                throw new IOException("Key 不对或没有权限（HTTP " + code + "），请到「AI 设置」核对 API Key");
            }
            if (code == 404) {
                throw new IOException("接口地址或模型名不对（HTTP 404），请用「测试连接」核对");
            }
            if (code == 429) {
                throw new IOException("请求太频繁或额度不足（HTTP 429），稍后再试或检查账户余额");
            }
            if (code < 200 || code >= 300) {
                throw new IOException("服务返回 HTTP " + code);
            }
            return body;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readAll(InputStream is) throws IOException {
        try (InputStream in = is) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }
}