package com.speedmaster.ui.home;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.*;
import com.speedmaster.R;
import com.speedmaster.data.model.DrillMode;
import com.speedmaster.ui.MainViewModel;

public class HomeFragment extends Fragment {

    private MainViewModel mainVm;
    private View          hubStatusDot;
    private TextView      hubStatusText;
    private RecyclerView  playerRecycler;
    private EditText      etNewPlayerName;
    private PlayerAdapter playerAdapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
            @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainVm          = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        hubStatusDot    = view.findViewById(R.id.hubStatusDot);
        hubStatusText   = view.findViewById(R.id.hubStatusText);
        playerRecycler  = view.findViewById(R.id.playerRecycler);
        etNewPlayerName = view.findViewById(R.id.etNewPlayerName);

        setupPlayerList(view);
        setupModeButtons(view);
        observeHub();
        observePlayers();
        observeSelectedPlayer();
        mainVm.connectHub();
    }

    private void setupPlayerList(View view) {
        playerAdapter = new PlayerAdapter(
            p -> mainVm.selectPlayer(p),
            p -> {
                mainVm.selectPlayer(p);
                Navigation.findNavController(view).navigate(R.id.action_home_to_history);
            });
        playerRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        playerRecycler.setAdapter(playerAdapter);

        view.findViewById(R.id.btnAddPlayer).setOnClickListener(v -> {
            String name = etNewPlayerName.getText().toString().trim();
            if (!name.isEmpty()) {
                mainVm.addOrSelectPlayer(name);
                etNewPlayerName.getText().clear();
            } else {
                etNewPlayerName.setError("Enter a name");
            }
        });
    }

    private void setupModeButtons(View view) {
        int[] btnIds = {
            R.id.btnCornerSequence, R.id.btnCornerPattern, R.id.btnCornerRandom,
            R.id.btnTimeSequence,   R.id.btnTimePattern,   R.id.btnTimeRandom
        };
        DrillMode[] modes = DrillMode.values();
        for (int i = 0; i < btnIds.length; i++) {
            final DrillMode mode = modes[i];
            view.findViewById(btnIds[i]).setOnClickListener(v -> {
                if (mainVm.getSelectedPlayer().getValue() == null) {
                    Toast.makeText(requireContext(),
                        "Select a player first", Toast.LENGTH_SHORT).show();
                    return;
                }
                mainVm.selectMode(mode);
                Navigation.findNavController(view).navigate(R.id.action_home_to_config);
            });
        }
    }

    private void observeHub() {
        mainVm.getHubConnected().observe(getViewLifecycleOwner(), connected -> {
            hubStatusDot.setBackgroundResource(
                connected ? R.drawable.dot_green : R.drawable.dot_red);
            hubStatusText.setText(connected ? "Hub connected" : "Hub disconnected");
        });
    }

    private void observePlayers() {
        mainVm.getAllPlayers().observe(getViewLifecycleOwner(),
            players -> playerAdapter.submitList(players));
    }

    private void observeSelectedPlayer() {
        mainVm.getSelectedPlayer().observe(getViewLifecycleOwner(),
            player -> playerAdapter.setSelected(player));
    }
}
