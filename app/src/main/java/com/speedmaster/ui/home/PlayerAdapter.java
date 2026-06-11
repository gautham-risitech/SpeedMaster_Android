package com.speedmaster.ui.home;

import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.speedmaster.R;
import com.speedmaster.data.model.Player;
import java.util.*;

public class PlayerAdapter extends RecyclerView.Adapter<PlayerAdapter.VH> {

    public interface OnClick { void onClick(Player player); }

    private List<Player> players    = new ArrayList<>();
    private long         selectedId = -1;
    private final OnClick onPlayer, onHistory;

    public PlayerAdapter(OnClick onPlayer, OnClick onHistory) {
        this.onPlayer  = onPlayer;
        this.onHistory = onHistory;
    }

    public void submitList(List<Player> list) {
        players = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setSelected(Player player) {
        selectedId = player != null ? player.playerId : -1;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_player, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        h.bind(players.get(pos));
    }

    @Override public int getItemCount() { return players.size(); }

    class VH extends RecyclerView.ViewHolder {
        TextView    tvName;
        ImageButton btnHistory;
        View        selectedBar;

        VH(View v) {
            super(v);
            tvName      = v.findViewById(R.id.tvPlayerName);
            btnHistory  = v.findViewById(R.id.btnPlayerHistory);
            selectedBar = v.findViewById(R.id.selectedIndicator);
        }

        void bind(Player player) {
            boolean sel = player.playerId == selectedId;
            tvName.setText(player.name);
            selectedBar.setVisibility(sel ? View.VISIBLE : View.INVISIBLE);
            itemView.setBackgroundResource(
                sel ? R.drawable.bg_player_selected : R.drawable.bg_player_normal);
            itemView.setOnClickListener(v -> onPlayer.onClick(player));
            btnHistory.setOnClickListener(v -> onHistory.onClick(player));
        }
    }
}
