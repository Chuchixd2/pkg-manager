package com.pkgmanager.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pkgmanager.R;
import com.pkgmanager.model.Game;
import com.pkgmanager.network.ApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ApiClient api;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // tabs
    private View tabCatalog, tabDownloads, tabPs4, tabConfig;
    private LinearLayout panelCatalog, panelDownloads, panelPs4, panelConfig;

    // catalog
    private RecyclerView rvCatalog;
    private GameAdapter catalogAdapter;
    private List<Game> allGames = new ArrayList<>();
    private TextView tvCatalogStatus;
    private ProgressBar pbCatalog;

    // downloads
    private RecyclerView rvDownloads;
    private GameAdapter downloadsAdapter;
    private List<Game> activeDownloads = new ArrayList<>();
    private TextView tvDownloadsEmpty;

    // ps4
    private TextView tvPs4Status, tvPs4Ip;
    private RecyclerView rvReady;
    private GameAdapter readyAdapter;
    private List<Game> readyGames = new ArrayList<>();

    // config
    private EditText etVpsUrl, etPs4Ip;
    private TextView tvVpsDot, tvPs4Dot;

    private Handler pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        api = new ApiClient(this);
        bindViews();
        setupTabs();
        setupConfig();
        setupCatalog();
        setupPolling();
        showTab(0);
    }

    private void bindViews() {
        tabCatalog   = findViewById(R.id.tab_catalog);
        tabDownloads = findViewById(R.id.tab_downloads);
        tabPs4       = findViewById(R.id.tab_ps4);
        tabConfig    = findViewById(R.id.tab_config);

        panelCatalog   = findViewById(R.id.panel_catalog);
        panelDownloads = findViewById(R.id.panel_downloads);
        panelPs4       = findViewById(R.id.panel_ps4);
        panelConfig    = findViewById(R.id.panel_config);

        rvCatalog       = findViewById(R.id.rv_catalog);
        tvCatalogStatus = findViewById(R.id.tv_catalog_status);
        pbCatalog       = findViewById(R.id.pb_catalog);

        rvDownloads     = findViewById(R.id.rv_downloads);
        tvDownloadsEmpty = findViewById(R.id.tv_downloads_empty);

        tvPs4Status = findViewById(R.id.tv_ps4_status);
        tvPs4Ip     = findViewById(R.id.tv_ps4_ip);
        rvReady     = findViewById(R.id.rv_ready);

        etVpsUrl = findViewById(R.id.et_vps_url);
        etPs4Ip  = findViewById(R.id.et_ps4_ip);
        tvVpsDot = findViewById(R.id.tv_vps_dot);
        tvPs4Dot = findViewById(R.id.tv_ps4_dot);
    }

    private void setupTabs() {
        tabCatalog.setOnClickListener(v -> showTab(0));
        tabDownloads.setOnClickListener(v -> showTab(1));
        tabPs4.setOnClickListener(v -> showTab(2));
        tabConfig.setOnClickListener(v -> showTab(3));
    }

    private void showTab(int idx) {
        panelCatalog.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        panelDownloads.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        panelPs4.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        panelConfig.setVisibility(idx == 3 ? View.VISIBLE : View.GONE);
        int[] ids = {R.id.tab_catalog, R.id.tab_downloads, R.id.tab_ps4, R.id.tab_config};
        for (int i = 0; i < ids.length; i++) {
            View t = findViewById(ids[i]);
            t.setAlpha(i == idx ? 1f : 0.5f);
        }
    }

    // ── CATÁLOGO ──────────────────────────────────────────────────────────────
    private void setupCatalog() {
        catalogAdapter = new GameAdapter(allGames, game -> {
            // descargar en VPS
            String id   = game.id + "_" + System.currentTimeMillis();
            String name = game.titleId + ".pkg";
            game.status   = Game.Status.DOWNLOADING;
            game.progress = 0;
            activeDownloads.add(game);
            downloadsAdapter.notifyDataSetChanged();
            updateDownloadsEmpty();

            api.downloadOnVps(id, game.pkgUrl, name, new ApiClient.SimpleCallback() {
                @Override public void onSuccess() {
                    mainHandler.post(() -> toast("Descargando: " + game.title));
                }
                @Override public void onError(String msg) {
                    mainHandler.post(() -> {
                        game.status = Game.Status.ERROR;
                        game.error  = msg;
                        downloadsAdapter.notifyDataSetChanged();
                        toast("Error: " + msg);
                    });
                }
            });
            showTab(1);
        });

        rvCatalog.setLayoutManager(new LinearLayoutManager(this));
        rvCatalog.setAdapter(catalogAdapter);

        pbCatalog.setVisibility(View.VISIBLE);
        tvCatalogStatus.setText("Cargando catálogo...");

        api.fetchCatalog(new ApiClient.CatalogCallback() {
            @Override public void onSuccess(List<Game> games) {
                mainHandler.post(() -> {
                    pbCatalog.setVisibility(View.GONE);
                    tvCatalogStatus.setText(games.size() + " juegos disponibles");
                    allGames.clear();
                    allGames.addAll(games);
                    catalogAdapter.notifyDataSetChanged();
                });
            }
            @Override public void onError(String msg) {
                mainHandler.post(() -> {
                    pbCatalog.setVisibility(View.GONE);
                    tvCatalogStatus.setText("Error al cargar catálogo");
                    toast("Error: " + msg);
                });
            }
        });

        // adaptadores de descargas y ready
        downloadsAdapter = new GameAdapter(activeDownloads, game -> {
            if (game.status == Game.Status.READY) sendToPs4(game);
        });
        rvDownloads.setLayoutManager(new LinearLayoutManager(this));
        rvDownloads.setAdapter(downloadsAdapter);

        readyAdapter = new GameAdapter(readyGames, this::sendToPs4);
        rvReady.setLayoutManager(new LinearLayoutManager(this));
        rvReady.setAdapter(readyAdapter);
    }

    private void sendToPs4(Game game) {
        String vpsUrl  = api.getVpsUrl();
        String pkgUrl  = vpsUrl + "/pkg/" + game.titleId + ".pkg";
        game.status    = Game.Status.SENDING;
        downloadsAdapter.notifyDataSetChanged();
        readyAdapter.notifyDataSetChanged();

        api.sendToPs4(pkgUrl, game.title, new ApiClient.SimpleCallback() {
            @Override public void onSuccess() {
                mainHandler.post(() -> toast("PS4 instalando: " + game.title));
            }
            @Override public void onError(String msg) {
                mainHandler.post(() -> {
                    game.status = Game.Status.READY;
                    downloadsAdapter.notifyDataSetChanged();
                    readyAdapter.notifyDataSetChanged();
                    toast("Error PS4: " + msg);
                });
            }
        });
    }

    // ── CONFIG ────────────────────────────────────────────────────────────────
    private void setupConfig() {
        etVpsUrl.setText(api.getVpsUrl());
        etPs4Ip.setText(api.getPs4Ip());
        updatePs4Label();

        Button btnSave = findViewById(R.id.btn_save_config);
        btnSave.setOnClickListener(v -> {
            String vps = etVpsUrl.getText().toString().trim();
            String ps4 = etPs4Ip.getText().toString().trim();
            api.saveConfig(vps, ps4);
            updatePs4Label();
            toast("Configuración guardada");
        });
    }

    private void updatePs4Label() {
        String ps4 = api.getPs4Ip();
        tvPs4Ip.setText(ps4.isEmpty() ? "No configurado" : "http://" + ps4 + ":12800");
    }

    // ── POLLING ───────────────────────────────────────────────────────────────
    private void setupPolling() {
        pollRunnable = new Runnable() {
            @Override public void run() {
                pollVps();
                pollPs4();
                pollHandler.postDelayed(this, 4000);
            }
        };
        pollHandler.postDelayed(pollRunnable, 2000);
    }

    private void pollVps() {
        api.fetchVpsStatus(new ApiClient.StatusCallback() {
            @Override public void onSuccess(JSONObject data) {
                mainHandler.post(() -> {
                    tvVpsDot.setText("● VPS online");
                    tvVpsDot.setTextColor(0xFF00FF9D);
                    try {
                        JSONArray arr = data.getJSONArray("downloads");
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject sv = arr.getJSONObject(i);
                            String status = sv.optString("status");
                            int progress  = sv.optInt("progress");
                            // actualizar estado local
                            for (Game g : activeDownloads) {
                                if (g.titleId.equals(sv.optString("name").replace(".pkg",""))) {
                                    g.progress = progress;
                                    g.speed    = sv.optString("speed");
                                    if ("ready".equals(status) && g.status != Game.Status.READY) {
                                        g.status = Game.Status.READY;
                                        if (!readyGames.contains(g)) readyGames.add(g);
                                        readyAdapter.notifyDataSetChanged();
                                    }
                                }
                            }
                            downloadsAdapter.notifyDataSetChanged();
                        }
                    } catch (Exception ignored) {}
                });
            }
            @Override public void onError() {
                mainHandler.post(() -> {
                    tvVpsDot.setText("● VPS offline");
                    tvVpsDot.setTextColor(0xFFFF3B5C);
                });
            }
        });
    }

    private void pollPs4() {
        api.pingPs4(alive -> mainHandler.post(() -> {
            if (alive) {
                tvPs4Dot.setText("● PS4 online");
                tvPs4Dot.setTextColor(0xFF00FF9D);
                tvPs4Status.setText("GoldHEN detectado");
            } else {
                tvPs4Dot.setText("● PS4 offline");
                tvPs4Dot.setTextColor(0xFFFF3B5C);
                tvPs4Status.setText("PS4 no detectada en la red");
            }
        }));
    }

    private void updateDownloadsEmpty() {
        tvDownloadsEmpty.setVisibility(activeDownloads.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        pollHandler.removeCallbacks(pollRunnable);
    }
}
