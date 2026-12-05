package com.pkgmanager.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.pkgmanager.R;
import com.pkgmanager.model.Game;

import java.util.List;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.VH> {

    public interface OnAction { void onAction(Game game); }

    private final List<Game> games;
    private final OnAction action;

    public GameAdapter(List<Game> games, OnAction action) {
        this.games  = games;
        this.action = action;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_game, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Game g = games.get(position);

        h.tvTitle.setText(g.title);
        h.tvMeta.setText(g.region + " · " + g.version + " · " + g.formattedSize());

        if (g.image != null && !g.image.isEmpty()) {
            Glide.with(h.ivCover.getContext())
                    .load(g.image)
                    .placeholder(R.drawable.ic_game_placeholder)
                    .into(h.ivCover);
        }

        switch (g.status) {
            case NONE:
                h.btnAction.setText("Descargar");
                h.btnAction.setEnabled(true);
                h.pb.setVisibility(View.GONE);
                h.tvSpeed.setVisibility(View.GONE);
                break;
            case DOWNLOADING:
                h.btnAction.setText(g.progress + "%");
                h.btnAction.setEnabled(false);
                h.pb.setVisibility(View.VISIBLE);
                h.pb.setProgress(g.progress);
                h.tvSpeed.setVisibility(!g.speed.isEmpty() ? View.VISIBLE : View.GONE);
                h.tvSpeed.setText(g.speed);
                break;
            case READY:
                h.btnAction.setText("→ PS4");
                h.btnAction.setEnabled(true);
                h.pb.setVisibility(View.GONE);
                h.tvSpeed.setVisibility(View.GONE);
                break;
            case SENDING:
                h.btnAction.setText("Enviando...");
                h.btnAction.setEnabled(false);
                h.pb.setVisibility(View.GONE);
                h.tvSpeed.setVisibility(View.GONE);
                break;
            case ERROR:
                h.btnAction.setText("Error");
                h.btnAction.setEnabled(false);
                h.tvSpeed.setVisibility(View.VISIBLE);
                h.tvSpeed.setText(g.error);
                break;
        }

        h.btnAction.setOnClickListener(v -> action.onAction(g));
    }

    @Override public int getItemCount() { return games.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivCover;
        TextView tvTitle, tvMeta, tvSpeed;
        ProgressBar pb;
        Button btnAction;

        VH(View v) {
            super(v);
            ivCover   = v.findViewById(R.id.iv_cover);
            tvTitle   = v.findViewById(R.id.tv_title);
            tvMeta    = v.findViewById(R.id.tv_meta);
            tvSpeed   = v.findViewById(R.id.tv_speed);
            pb        = v.findViewById(R.id.pb_progress);
            btnAction = v.findViewById(R.id.btn_action);
        }
    }
}
