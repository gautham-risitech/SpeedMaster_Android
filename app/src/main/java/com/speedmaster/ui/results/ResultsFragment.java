package com.speedmaster.ui.results;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.*;
import com.speedmaster.R;
import com.speedmaster.data.model.*;
import com.speedmaster.ui.MainViewModel;
import java.text.SimpleDateFormat;
import java.util.*;

// ─────────────────────────────────────────────────────────────────────────────
// ResultsFragment
// ─────────────────────────────────────────────────────────────────────────────
public class ResultsFragment extends Fragment {

    private MainViewModel mainVm;
    private TextView tvPlayerMode, tvDate, tvTotalTime, tvTotalTimeLabel,
                     tvAvgReaction, tvHitsMisses;

    // Per-corner card views (2×3 grid in player perspective)
    private View cardL1, cardR1, cardL2, cardR2, cardL3, cardR3;
    private final SimpleDateFormat sdf =
        new SimpleDateFormat("dd MMM yyyy  HH:mm", Locale.getDefault());

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i,
            @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_results, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainVm = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        tvPlayerMode      = view.findViewById(R.id.tvPlayerMode);
        tvDate            = view.findViewById(R.id.tvResultsDate);
        tvTotalTime       = view.findViewById(R.id.tvTotalTime);
        tvTotalTimeLabel  = view.findViewById(R.id.tvTotalTimeLabel);
        tvAvgReaction     = view.findViewById(R.id.tvAvgReaction);
        tvHitsMisses      = view.findViewById(R.id.tvHitsMisses);

        cardL1 = view.findViewById(R.id.cardL1); cardR1 = view.findViewById(R.id.cardR1);
        cardL2 = view.findViewById(R.id.cardL2); cardR2 = view.findViewById(R.id.cardR2);
        cardL3 = view.findViewById(R.id.cardL3); cardR3 = view.findViewById(R.id.cardR3);

        view.findViewById(R.id.btnResultsDone).setOnClickListener(v ->
            Navigation.findNavController(view).navigate(R.id.action_results_to_home));
        view.findViewById(R.id.btnViewHistory).setOnClickListener(v ->
            Navigation.findNavController(view).navigate(R.id.action_results_to_history));

        mainVm.getDrillSummary().observe(getViewLifecycleOwner(), summary -> {
            if (summary != null) renderSummary(summary);
        });
    }

    private void renderSummary(DrillSummary summary) {
        DrillMode mode = DrillMode.valueOf(summary.drill.mode);
        tvPlayerMode.setText(summary.player.name + "  ·  " + mode.displayName);
        tvDate.setText(sdf.format(new Date(summary.drill.startedAt)));

        if (mode.isTimeBased) {
            tvTotalTimeLabel.setText("Total Corners");
            tvTotalTime.setText(String.valueOf(summary.totalHits()));
        } else {
            tvTotalTimeLabel.setText("Total Time");
            long sec = summary.drill.totalTimeMs / 1000;
            tvTotalTime.setText(String.format("%d:%02d", sec/60, sec%60));
        }

        tvAvgReaction.setText(summary.totalAvgReactionMs() > 0
            ? summary.totalAvgReactionMs() + " ms" : "—");
        tvHitsMisses.setText(summary.totalHits() + " hits · " + summary.totalMisses() + " misses");

        // Per-corner cards
        String[] cids = {"L1","R1","L2","R2","L3","R3"};
        View[]   cards = {cardL1, cardR1, cardL2, cardR2, cardL3, cardR3};
        for (int i = 0; i < cids.length; i++) {
            Long avg = summary.cornerAverages.get(cids[i]);
            TextView lbl = cards[i].findViewById(R.id.tvCornerLabel);
            TextView val = cards[i].findViewById(R.id.tvCornerAvg);
            lbl.setText(cids[i]);
            val.setText(avg != null ? avg + " ms" : "—");
            cards[i].setAlpha(avg != null ? 1.0f : 0.4f);
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HistoryFragment
// ─────────────────────────────────────────────────────────────────────────────
class HistoryFragment extends Fragment {

    private MainViewModel  mainVm;
    private RecyclerView   recycler;
    private TextView       tvEmpty, tvTitle;
    private HistoryAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i,
            @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_history, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainVm  = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        tvTitle = view.findViewById(R.id.tvHistoryTitle);
        recycler = view.findViewById(R.id.historyRecycler);
        tvEmpty  = view.findViewById(R.id.tvHistoryEmpty);

        adapter = new HistoryAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        Player p = mainVm.getSelectedPlayer().getValue();
        tvTitle.setText(p != null ? p.name + "'s History" : "All Drills");

        androidx.lifecycle.LiveData<List<Drill>> source =
            p != null ? mainVm.getDrillsForPlayer(p.playerId) : mainVm.getAllDrills();

        source.observe(getViewLifecycleOwner(), drills -> {
            tvEmpty.setVisibility(drills.isEmpty() ? View.VISIBLE : View.GONE);
            recycler.setVisibility(drills.isEmpty() ? View.GONE : View.VISIBLE);
            adapter.submitList(drills);
        });

        view.findViewById(R.id.btnHistoryBack).setOnClickListener(v ->
            Navigation.findNavController(view).popBackStack());
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HistoryAdapter
// ─────────────────────────────────────────────────────────────────────────────
class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {

    private List<Drill> drills = new ArrayList<>();
    private final SimpleDateFormat sdf =
        new SimpleDateFormat("dd MMM  HH:mm", Locale.getDefault());

    public void submitList(List<Drill> list) {
        drills = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_history_drill, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(drills.get(pos)); }
    @Override public int getItemCount() { return drills.size(); }

    class VH extends RecyclerView.ViewHolder {
        TextView tvMode, tvDate, tvSummary;
        VH(View v) { super(v);
            tvMode    = v.findViewById(R.id.tvHistoryMode);
            tvDate    = v.findViewById(R.id.tvHistoryDate);
            tvSummary = v.findViewById(R.id.tvHistorySummary); }

        void bind(Drill drill) {
            DrillMode mode = null;
            try { mode = DrillMode.valueOf(drill.mode); } catch (Exception ignored) {}
            tvMode.setText(mode != null ? mode.displayName : drill.mode);
            tvDate.setText(sdf.format(new Date(drill.startedAt)));
            if (!drill.completed) {
                tvSummary.setText("Aborted");
            } else if (mode != null && mode.isTimeBased) {
                tvSummary.setText(drill.totalCorners + " corners");
            } else {
                long sec = drill.totalTimeMs / 1000;
                tvSummary.setText(String.format("%d:%02d", sec/60, sec%60));
            }
        }
    }
}
