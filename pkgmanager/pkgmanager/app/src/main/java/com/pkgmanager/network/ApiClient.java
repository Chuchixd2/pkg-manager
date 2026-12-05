package com.pkgmanager.network;

import android.content.Context;
import android.content.SharedPreferences;

import com.pkgmanager.model.Game;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ApiClient {

    private static final String CATALOG_URL = "https://gamesps.blitzps4.com/games.json";
    private static final MediaType JSON = MediaType.get("application/json");

    private final OkHttpClient client;
    private final SharedPreferences prefs;

    public ApiClient(Context ctx) {
        this.prefs = ctx.getSharedPreferences("config", Context.MODE_PRIVATE);
        this.client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public String getVpsUrl() {
        return prefs.getString("vps_url", "");
    }

    public String getPs4Ip() {
        return prefs.getString("ps4_ip", "");
    }

    public void saveConfig(String vpsUrl, String ps4Ip) {
        prefs.edit()
                .putString("vps_url", vpsUrl.replaceAll("/$", ""))
                .putString("ps4_ip", ps4Ip)
                .apply();
    }

    // ── CATÁLOGO BlitzPS4 ────────────────────────────────────────────────────
    public interface CatalogCallback {
        void onSuccess(List<Game> games);
        void onError(String msg);
    }

    public void fetchCatalog(CatalogCallback cb) {
        Request req = new Request.Builder().url(CATALOG_URL).build();
        client.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                cb.onError(e.getMessage());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                try {
                    String body = response.body().string();
                    JSONArray arr = new JSONArray(body);
                    List<Game> games = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        Game g = new Game();
                        g.id          = o.optString("id");
                        g.title       = o.optString("title");
                        g.titleId     = o.optString("titleId");
                        g.region      = o.optString("region");
                        g.version     = o.optString("version");
                        g.size        = o.optLong("size");
                        g.image       = o.optString("image");
                        g.pkgUrl      = o.optString("pkg");
                        g.description = o.optString("description");
                        games.add(g);
                    }
                    cb.onSuccess(games);
                } catch (Exception e) {
                    cb.onError(e.getMessage());
                }
            }
        });
    }

    // ── VPS STATUS ────────────────────────────────────────────────────────────
    public interface StatusCallback {
        void onSuccess(JSONObject data);
        void onError();
    }

    public void fetchVpsStatus(StatusCallback cb) {
        String url = getVpsUrl();
        if (url.isEmpty()) { cb.onError(); return; }
        Request req = new Request.Builder().url(url + "/status").build();
        client.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { cb.onError(); }
            @Override public void onResponse(Call call, Response response) throws IOException {
                try { cb.onSuccess(new JSONObject(response.body().string())); }
                catch (Exception e) { cb.onError(); }
            }
        });
    }

    // ── DESCARGAR EN VPS ──────────────────────────────────────────────────────
    public interface SimpleCallback {
        void onSuccess();
        void onError(String msg);
    }

    public void downloadOnVps(String id, String pkgUrl, String name, SimpleCallback cb) {
        String url = getVpsUrl();
        if (url.isEmpty()) { cb.onError("VPS no configurado"); return; }
        try {
            JSONObject body = new JSONObject();
            body.put("id", id);
            body.put("url", pkgUrl);
            body.put("name", name);
            Request req = new Request.Builder()
                    .url(url + "/download")
                    .post(RequestBody.create(body.toString(), JSON))
                    .build();
            client.newCall(req).enqueue(new Callback() {
                @Override public void onFailure(Call call, IOException e) { cb.onError(e.getMessage()); }
                @Override public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) cb.onSuccess();
                    else cb.onError("VPS error: " + response.code());
                }
            });
        } catch (Exception e) { cb.onError(e.getMessage()); }
    }

    // ── ENVIAR A PS4 VÍA VPS ─────────────────────────────────────────────────
    public void sendToPs4(String pkgUrl, String name, SimpleCallback cb) {
        String vps   = getVpsUrl();
        String ps4ip = getPs4Ip();
        if (vps.isEmpty())   { cb.onError("VPS no configurado"); return; }
        if (ps4ip.isEmpty()) { cb.onError("IP de PS4 no configurada"); return; }
        try {
            JSONObject body = new JSONObject();
            body.put("pkgUrl", pkgUrl);
            body.put("ps4Ip", ps4ip);
            body.put("name", name);
            Request req = new Request.Builder()
                    .url(vps + "/send-to-ps4")
                    .post(RequestBody.create(body.toString(), JSON))
                    .build();
            client.newCall(req).enqueue(new Callback() {
                @Override public void onFailure(Call call, IOException e) { cb.onError(e.getMessage()); }
                @Override public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) cb.onSuccess();
                    else cb.onError("PS4 error: " + response.code());
                }
            });
        } catch (Exception e) { cb.onError(e.getMessage()); }
    }

    // ── PING PS4 FTP ──────────────────────────────────────────────────────────
    public interface PingCallback {
        void onResult(boolean alive);
    }

    public void pingPs4(PingCallback cb) {
        String ps4ip = getPs4Ip();
        if (ps4ip.isEmpty()) { cb.onResult(false); return; }
        Request req = new Request.Builder()
                .url("http://" + ps4ip + ":2121")
                .build();
        OkHttpClient fast = client.newBuilder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .build();
        fast.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { cb.onResult(false); }
            @Override public void onResponse(Call call, Response response) throws IOException { cb.onResult(true); }
        });
    }
}
