package com.speedmaster.ui.drill;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.speedmaster.R;
import com.speedmaster.service.DrillState;
import com.speedmaster.ui.MainViewModel;

public class DrillFragment extends Fragment {

    private MainViewModel mainVm;
    private CourtMapView  courtMapView;
    private TextView      tvLastReaction, tvHitCounter, tvCountdown;
    private View          countdownSection;
    private Button        btnAbort;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i,
            @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_drill, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainVm           = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        courtMapView     = view.findViewById(R.id.courtMapView);
        tvLastReaction   = view.findViewById(R.id.tvLastReaction);
        tvHitCounter     = view.findViewById(R.id.tvHitCounter);
        tvCountdown      = view.findViewById(R.id.tvCountdown);
        countdownSection = view.findViewById(R.id.countdownSection);
        btnAbort         = view.findViewById(R.id.btnAbort);

        btnAbort.setOnClickListener(v -> confirmAbort(view));
        observeDrillState(view);
    }

    private void observeDrillState(View view) {
        mainVm.getDrillState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            switch (state.status) {
                case WAKING:
                    tvLastReaction.setText("Waking up corners…");
                    tvHitCounter.setText("");
                    courtMapView.setAllIdle();
                    break;
                case ACTIVE:
                    renderActive(state);
                    break;
                case PAUSED:
                    renderPaused(state);
                    break;
                case COMPLETED:
                    Navigation.findNavController(view).navigate(R.id.action_drill_to_results);
                    break;
                default: break;
            }
        });
    }

    private void renderActive(DrillState state) {
        courtMapView.setActiveCorner(state.activeCorner, state.ciuStatuses);

        tvLastReaction.setText(state.lastReactionMs != null
            ? "Last: " + state.lastReactionMs + " ms" : "Go!");

        tvHitCounter.setText(state.totalExpected > 0
            ? state.hitsCompleted + " / " + state.totalExpected
            : state.hitsCompleted + " hits");

        if (state.remainingSeconds != null) {
            countdownSection.setVisibility(View.VISIBLE);
            int m = state.remainingSeconds / 60;
            int s = state.remainingSeconds % 60;
            tvCountdown.setText(String.format("%d:%02d", m, s));
            tvCountdown.setTextColor(ContextCompat.getColor(requireContext(),
                state.remainingSeconds <= 10 ? R.color.coral : R.color.white));
        } else {
            countdownSection.setVisibility(View.GONE);
        }
    }

    private void renderPaused(DrillState state) {
        courtMapView.setPaused();
        String title, message;
        if (state.pauseReason == DrillState.PauseReason.CIU_UNREACHABLE) {
            title   = "Corner Unreachable";
            message = "The corner indicator is not responding after 3 attempts.\n\nCheck the unit is powered on and within range.";
        } else {
            title   = "Corner Went Offline";
            message = "The active corner indicator lost connection.\n\nCheck the unit is powered on.";
        }
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Retry", (d, w) -> mainVm.resumeDrill())
            .setNegativeButton("Abort Drill", (d, w) -> mainVm.abortDrill())
            .show();
    }

    private void confirmAbort(View view) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Abort Drill?")
            .setMessage("The drill will end and partial results will be saved.")
            .setPositiveButton("Abort", (d, w) -> mainVm.abortDrill())
            .setNegativeButton("Continue", null)
            .show();
    }
}
