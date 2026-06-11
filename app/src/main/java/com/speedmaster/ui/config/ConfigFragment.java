package com.speedmaster.ui.config;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.speedmaster.R;
import com.speedmaster.data.model.*;
import com.speedmaster.ui.MainViewModel;
import java.util.*;

public class ConfigFragment extends Fragment {

    private MainViewModel mainVm;
    private DrillMode     mode;

    // Corner toggle buttons (player perspective: L on left, R on right)
    private ToggleButton btnL1, btnR1, btnL2, btnR2, btnL3, btnR3;
    private final List<String>       selectedCorners = new ArrayList<>();
    private final List<String>       patternOrder    = new ArrayList<>();

    // Stepper values
    private int sets            = 1;
    private int totalCorners    = 6;
    private int durationSeconds = 60;

    // Views
    private TextView tvTitle, tvPlayerName, tvPatternOrder, tvSetsValue,
                     tvTotalCornersValue, tvDurationValue;
    private View     patternSection, setsSection, totalCornersSection, durationSection;
    private Button   btnStartDrill;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i,
            @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_config, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainVm = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        mode   = mainVm.getSelectedMode().getValue();
        if (mode == null) mode = DrillMode.CORNER_SEQUENCE;

        bindViews(view);
        configureForMode();
        setupCornerButtons();
        setupSteppers(view);
        setupStartButton(view);
        view.findViewById(R.id.btnConfigBack).setOnClickListener(
            v -> Navigation.findNavController(view).popBackStack());
    }

    // ── Bind views ────────────────────────────────────────────────────────────

    private void bindViews(View v) {
        tvTitle              = v.findViewById(R.id.tvConfigTitle);
        tvPlayerName         = v.findViewById(R.id.tvConfigPlayerName);
        tvPatternOrder       = v.findViewById(R.id.tvPatternOrder);
        tvSetsValue          = v.findViewById(R.id.tvSetsValue);
        tvTotalCornersValue  = v.findViewById(R.id.tvTotalCornersValue);
        tvDurationValue      = v.findViewById(R.id.tvDurationValue);
        patternSection       = v.findViewById(R.id.patternOrderSection);
        setsSection          = v.findViewById(R.id.setsSection);
        totalCornersSection  = v.findViewById(R.id.totalCornersSection);
        durationSection      = v.findViewById(R.id.durationSection);
        btnStartDrill        = v.findViewById(R.id.btnStartDrill);
        btnL1 = v.findViewById(R.id.btnCornerL1); btnR1 = v.findViewById(R.id.btnCornerR1);
        btnL2 = v.findViewById(R.id.btnCornerL2); btnR2 = v.findViewById(R.id.btnCornerR2);
        btnL3 = v.findViewById(R.id.btnCornerL3); btnR3 = v.findViewById(R.id.btnCornerR3);

        tvTitle.setText(mode.displayName);
        Player p = mainVm.getSelectedPlayer().getValue();
        tvPlayerName.setText("Player: " + (p != null ? p.name : "—"));
        updateStepperDisplays();
    }

    // ── Mode-specific section visibility ──────────────────────────────────────

    private void configureForMode() {
        boolean isPattern  = mode == DrillMode.CORNER_PATTERN || mode == DrillMode.TIME_PATTERN;
        boolean isRandom   = mode == DrillMode.CORNER_RANDOM  || mode == DrillMode.TIME_RANDOM;
        boolean isTimeBased = mode.isTimeBased;

        patternSection.setVisibility(isPattern ? View.VISIBLE : View.GONE);
        setsSection.setVisibility(!isTimeBased && !isRandom ? View.VISIBLE : View.GONE);
        totalCornersSection.setVisibility(isRandom && !isTimeBased ? View.VISIBLE : View.GONE);
        durationSection.setVisibility(isTimeBased ? View.VISIBLE : View.GONE);
    }

    // ── Corner buttons ────────────────────────────────────────────────────────

    private void setupCornerButtons() {
        // Map: cornerId → button
        String[]        ids  = {"L1","R1","L2","R2","L3","R3"};
        ToggleButton[]  btns = {btnL1, btnR1, btnL2, btnR2, btnL3, btnR3};
        boolean isPattern = mode == DrillMode.CORNER_PATTERN || mode == DrillMode.TIME_PATTERN;

        for (int i = 0; i < ids.length; i++) {
            final String cid = ids[i];
            final ToggleButton btn = btns[i];
            btn.setTextOff(cid); btn.setTextOn(cid); btn.setChecked(false);
            btn.setOnClickListener(v -> {
                if (isPattern) handlePatternTap(cid, btn);
                else           handleToggleTap(cid, btn);
                updateStartButtonState();
            });
        }
    }

    private void handleToggleTap(String cid, ToggleButton btn) {
        if (btn.isChecked()) selectedCorners.add(cid);
        else selectedCorners.remove(cid);
    }

    private void handlePatternTap(String cid, ToggleButton btn) {
        if (patternOrder.contains(cid)) {
            if (patternOrder.get(patternOrder.size()-1).equals(cid)) {
                patternOrder.remove(patternOrder.size()-1);
                btn.setChecked(false);
            } else {
                btn.setChecked(true);
                Toast.makeText(requireContext(),
                    "Remove from end of pattern first", Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            patternOrder.add(cid);
            btn.setChecked(true);
        }
        updatePatternLabels();
        updatePatternDisplay();
    }

    private void updatePatternLabels() {
        String[] ids  = {"L1","R1","L2","R2","L3","R3"};
        ToggleButton[] btns = {btnL1,btnR1,btnL2,btnR2,btnL3,btnR3};
        for (int i=0;i<ids.length;i++) {
            int idx = patternOrder.indexOf(ids[i]);
            String label = idx>=0 ? ids[i]+"("+(idx+1)+")" : ids[i];
            btns[i].setTextOn(label);
        }
    }

    private void updatePatternDisplay() {
        if (patternOrder.isEmpty())
            tvPatternOrder.setText("Tap corners in the order you want them");
        else
            tvPatternOrder.setText("Pattern: " + android.text.TextUtils.join(" → ", patternOrder));
    }

    // ── Steppers ──────────────────────────────────────────────────────────────

    private void setupSteppers(View v) {
        v.findViewById(R.id.btnSetsDecrement).setOnClickListener(b -> {
            if (sets > 1) { sets--; updateStepperDisplays(); }});
        v.findViewById(R.id.btnSetsIncrement).setOnClickListener(b -> {
            if (sets < 10) { sets++; updateStepperDisplays(); }});
        v.findViewById(R.id.btnTotalDecrement).setOnClickListener(b -> {
            if (totalCorners > 2) { totalCorners--; updateStepperDisplays(); }});
        v.findViewById(R.id.btnTotalIncrement).setOnClickListener(b -> {
            if (totalCorners < 50) { totalCorners++; updateStepperDisplays(); }});
        v.findViewById(R.id.btnDurationDecrement).setOnClickListener(b -> {
            if (durationSeconds > 30) { durationSeconds -= 30; updateStepperDisplays(); }});
        v.findViewById(R.id.btnDurationIncrement).setOnClickListener(b -> {
            if (durationSeconds < 300) { durationSeconds += 30; updateStepperDisplays(); }});
    }

    private void updateStepperDisplays() {
        tvSetsValue.setText(String.valueOf(sets));
        tvTotalCornersValue.setText(String.valueOf(totalCorners));
        tvDurationValue.setText(durationSeconds + "s");
    }

    // ── Start button ──────────────────────────────────────────────────────────

    private void setupStartButton(View view) {
        updateStartButtonState();
        btnStartDrill.setOnClickListener(v -> {
            DrillConfig config = buildConfig();
            if (config == null) return;
            mainVm.startDrill(config);
            Navigation.findNavController(view).navigate(R.id.action_config_to_drill);
        });
    }

    private DrillConfig buildConfig() {
        DrillConfig c = new DrillConfig();
        c.mode = mode;
        switch (mode) {
            case CORNER_SEQUENCE: case TIME_SEQUENCE:
                if (selectedCorners.size() < 2) {
                    Toast.makeText(requireContext(),"Select at least 2 corners",Toast.LENGTH_SHORT).show();
                    return null;
                }
                c.selectedCorners = new ArrayList<>(selectedCorners);
                c.sets = sets; c.durationSeconds = durationSeconds; break;
            case CORNER_PATTERN: case TIME_PATTERN:
                if (patternOrder.size() < 2) {
                    Toast.makeText(requireContext(),"Add at least 2 corners to pattern",Toast.LENGTH_SHORT).show();
                    return null;
                }
                c.patternOrder = new ArrayList<>(patternOrder);
                c.sets = sets; c.durationSeconds = durationSeconds; break;
            case CORNER_RANDOM:
                if (selectedCorners.isEmpty()) {
                    Toast.makeText(requireContext(),"Select at least 1 corner",Toast.LENGTH_SHORT).show();
                    return null;
                }
                c.selectedCorners = new ArrayList<>(selectedCorners);
                c.totalCorners = totalCorners; break;
            case TIME_RANDOM:
                if (selectedCorners.isEmpty()) {
                    Toast.makeText(requireContext(),"Select at least 1 corner",Toast.LENGTH_SHORT).show();
                    return null;
                }
                c.selectedCorners = new ArrayList<>(selectedCorners);
                c.durationSeconds = durationSeconds; break;
        }
        return c;
    }

    private void updateStartButtonState() {
        boolean isPattern = mode == DrillMode.CORNER_PATTERN || mode == DrillMode.TIME_PATTERN;
        boolean valid;
        if (isPattern) valid = patternOrder.size() >= 2;
        else if (mode == DrillMode.CORNER_RANDOM || mode == DrillMode.TIME_RANDOM)
            valid = !selectedCorners.isEmpty();
        else valid = selectedCorners.size() >= 2;
        btnStartDrill.setEnabled(valid);
        btnStartDrill.setAlpha(valid ? 1.0f : 0.4f);
    }
}
