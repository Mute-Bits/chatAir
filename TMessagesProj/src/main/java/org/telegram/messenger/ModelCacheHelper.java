package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Fetches and caches available model IDs from OpenAI-compatible (incl. llama.cpp),
 * Gemini, and Claude endpoints so the app doesn't rely solely on hardcoded model lists.
 */
public class ModelCacheHelper {

    public interface ModelsCallback {
        void onSuccess(List<String> models, boolean fromCache);
        void onError(String error);
    }

    private static final String PREFS_NAME = "chatair_model_cache";
    private static final long CACHE_TTL_MS = 6L * 60L * 60L * 1000L; // 6 hours
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private static String normalizeBaseUrl(String baseUrl, String defaultUrl) {
        String url = TextUtils.isEmpty(baseUrl) ? defaultUrl : baseUrl.trim();
        if (!url.endsWith("/")) {
            url += "/";
        }
        return url;
    }

    private static String cacheKey(String provider, String baseUrl) {
        return provider + "_" + (baseUrl == null ? "" : baseUrl.trim());
    }

    public static List<String> getCachedModels(Context context, String provider, String baseUrl, boolean ignoreTtl) {
        List<String> result = new ArrayList<>();
        if (context == null) return result;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String key = cacheKey(provider, baseUrl);
        long ts = prefs.getLong(key + "_ts", 0);
        if (!ignoreTtl && (System.currentTimeMillis() - ts) > CACHE_TTL_MS) {
            return result;
        }
        String raw = prefs.getString(key + "_json", null);
        if (TextUtils.isEmpty(raw)) return result;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String m = arr.optString(i);
                if (!TextUtils.isEmpty(m)) {
                    result.add(m);
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private static void saveCachedModels(Context context, String provider, String baseUrl, List<String> models) {
        if (context == null) return;
        JSONArray arr = new JSONArray();
        for (String m : models) {
            arr.put(m);
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String key = cacheKey(provider, baseUrl);
        prefs.edit()
                .putString(key + "_json", arr.toString())
                .putLong(key + "_ts", System.currentTimeMillis())
                .apply();
    }

    public static void fetchModels(Context context, String provider, String baseUrl, String apiKey, boolean forceRefresh, ModelsCallback callback) {
        if (!forceRefresh) {
            List<String> cached = getCachedModels(context, provider, baseUrl, false);
            if (!cached.isEmpty()) {
                AndroidUtilities.runOnUIThread(() -> callback.onSuccess(cached, true));
                return;
            }
        }

        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String endpoint;
                if ("gemini".equals(provider)) {
                    String base = normalizeBaseUrl(baseUrl, UserConfig.defaultApiServerGoogle);
                    endpoint = base + "v1beta/models" + (TextUtils.isEmpty(apiKey) ? "" : "?key=" + apiKey.trim());
                } else if ("claude".equals(provider)) {
                    String base = normalizeBaseUrl(baseUrl, UserConfig.defaultApiServerClaude);
                    endpoint = base.endsWith("v1/") ? base + "models" : base + "v1/models";
                } else {
                    String base = normalizeBaseUrl(baseUrl, UserConfig.defaultApiServer);
                    endpoint = base.endsWith("v1/") ? base + "models" : base + "v1/models";
                }

                conn = (HttpURLConnection) new URL(endpoint).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Accept", "application/json");

                if ("claude".equals(provider)) {
                    if (!TextUtils.isEmpty(apiKey)) {
                        conn.setRequestProperty("x-api-key", apiKey.trim());
                    }
                    conn.setRequestProperty("anthropic-version", "2023-06-01");
                } else if (!"gemini".equals(provider) && !TextUtils.isEmpty(apiKey)) {
                    conn.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
                }

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    String msg = "HTTP " + code;
                    AndroidUtilities.runOnUIThread(() -> callback.onError(msg));
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                List<String> models = new ArrayList<>();

                if ("gemini".equals(provider)) {
                    JSONArray arr = json.optJSONArray("models");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject item = arr.optJSONObject(i);
                            if (item == null) continue;
                            String name = item.optString("name", "");
                            if (name.startsWith("models/")) {
                                name = name.substring(7);
                            }
                            if (!TextUtils.isEmpty(name)) {
                                models.add(name);
                            }
                        }
                    }
                } else {
                    JSONArray arr = json.optJSONArray("data");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject item = arr.optJSONObject(i);
                            if (item == null) continue;
                            String id = item.optString("id", "");
                            if (!TextUtils.isEmpty(id)) {
                                models.add(id);
                            }
                        }
                    }
                }

                if (models.isEmpty()) {
                    AndroidUtilities.runOnUIThread(() -> callback.onError("No models returned"));
                    return;
                }

                saveCachedModels(context, provider, baseUrl, models);
                AndroidUtilities.runOnUIThread(() -> callback.onSuccess(models, false));
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                AndroidUtilities.runOnUIThread(() -> callback.onError(msg));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }
}
