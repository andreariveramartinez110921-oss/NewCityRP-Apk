package com.newcityrp.launcher;

import android.content.Context;

import com.joom.paranoid.Obfuscate;

import org.json.JSONObject;
import org.json.JSONException;

@Obfuscate
public class InfoRepository {
    private static final long CACHE_EXPIRY_TIME = 3600 * 1000; // 1 hour in milliseconds

    private final CacheManager cacheManager;
    private final HttpClient httpClient;
    private LogManager logManager;
    private final Context context;

    public InfoRepository(Context context) {
        this.cacheManager = new CacheManager(context);
        this.httpClient = new HttpClient(context);
        this.context = context;
    }

    public interface DataCallback {
        void onSuccess(JSONObject data);
        void onFailure(String error);
    }

    public void fetchServerInfo(DataCallback callback) {
        logManager = new LogManager(context);
        String cachedData = cacheManager.getCache(cacheManager.SERVER_INFO_KEY, CACHE_EXPIRY_TIME);
        if (cachedData != null) {
            try {
                JSONObject cacheObject = new JSONObject(cachedData);
                callback.onSuccess(cacheObject);
            } catch (JSONException e) {
                logManager.logError("[fetchServerInfo]Error: ",e.toString());
                callback.onFailure(e.getMessage());
            }
        } else {
            httpClient.fetchData("serverinfo.json", new HttpClient.DataCallback() {
                @Override
                public void onSuccess(JSONObject data) {
                    cacheManager.saveCache(cacheManager.SERVER_INFO_KEY, data.toString());
                    callback.onSuccess(data);
                }

                @Override
                public void onFailure(String error) {
                    callback.onFailure(error);
                }
            });
        }
    }

    public void fetchVersionInfo(DataCallback callback) {
        logManager = new LogManager(context);
        String cachedData = cacheManager.getCache(cacheManager.SERVER_VERSION_KEY, CACHE_EXPIRY_TIME);
        if (cachedData != null) {
            try {
                JSONObject cacheObject = new JSONObject(cachedData);
                callback.onSuccess(cacheObject);
            } catch (JSONException e) {
                logManager.logError("[fetchVersionInfo]Error: ",e.toString());
                callback.onFailure(e.getMessage());
            }
        } else {
            httpClient.fetchData("version.json", new HttpClient.DataCallback() {
                @Override
                public void onSuccess(JSONObject data) {
                    cacheManager.saveCache(cacheManager.SERVER_VERSION_KEY, data.toString());
                    callback.onSuccess(data);
                }

                @Override
                public void onFailure(String error) {
                    callback.onFailure(error);
                }
            });
        }
    }
}
