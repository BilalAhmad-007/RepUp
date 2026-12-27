package com.bilalahmad.repup.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bilalahmad.repup.R;
import com.bilalahmad.repup.adapter.WorkoutAdapter;
import com.bilalahmad.repup.databinding.FragmentHistoryBinding;
import com.bilalahmad.repup.viewmodel.MainViewModel;

import java.util.Locale;

public class HistoryFragment extends Fragment {
    private FragmentHistoryBinding binding;
    private WorkoutAdapter adapter;
    private MainViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);

        setupFilterSpinner();
        setupRecyclerView();
        observeViewModel();

        binding.btnGoToPlan.setOnClickListener(v -> {
            if (getActivity() instanceof com.bilalahmad.repup.MainActivity) {
                ((com.bilalahmad.repup.MainActivity) getActivity()).navigateToPlansSection();
            }
        });
        return binding.getRoot();
    }

    private void setupFilterSpinner() {
        String[] filterOptions = {"All Workouts", "Push", "Pull", "Legs", "Cardio"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                R.layout.item_spinner,
                filterOptions
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        binding.spinnerFilter.setAdapter(adapter);
    }

    private void setupRecyclerView() {
        binding.rvWorkoutJournal.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new WorkoutAdapter();

        adapter.setOnItemLongClickListener(session -> {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete Workout Log?")
                    .setMessage("Are you sure you want to delete '" + session.getWorkoutTitle() + "'?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        viewModel.deleteSession(session);
                        android.widget.Toast.makeText(
                                requireContext(),
                                "Workout log deleted",
                                android.widget.Toast.LENGTH_SHORT
                        ).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        adapter.setOnViewWorkoutClickListener(session -> {
            com.bilalahmad.repup.dialog.SessionDetailBottomSheet detailSheet =
                    com.bilalahmad.repup.dialog.SessionDetailBottomSheet.newInstance(session);
            detailSheet.show(getChildFragmentManager(), "SessionDetailBottomSheet");
        });

        binding.rvWorkoutJournal.setAdapter(adapter);
    }

    private void observeViewModel() {
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        viewModel.getAllWorkouts().observe(getViewLifecycleOwner(), workouts -> {
            if (workouts != null) {
                adapter.setWorkouts(workouts);
                // 1. Total workouts
                int totalWorkouts = workouts.size();
                binding.tvTotalWorkoutsCount.setText(String.valueOf(totalWorkouts));

                // 2. Time invested (in hours) & 3. Exercises completed
                int totalMinutes = 0;
                int totalExercisesCompleted = 0;

                for (com.bilalahmad.repup.database.WorkoutSession session : workouts) {
                    totalMinutes += session.getDurationMinutes();
                    totalExercisesCompleted += countExercisesInSession(session);
                }

                double hours = totalMinutes / 60.0;
                binding.tvTotalTimeInvested.setText(String.format(Locale.US, "%.1f", hours));
                binding.tvTotalExercisesCount.setText(String.valueOf(totalExercisesCompleted));
            }
        });
    }

    private int countExercisesInSession(com.bilalahmad.repup.database.WorkoutSession session) {
        String breakdown = session.getSetsBreakdown();
        if (breakdown != null && !breakdown.trim().isEmpty()) {
            int count = 0;
            String[] blocks = breakdown.split("\\|");
            for (String block : blocks) {
                String[] parts = block.split(":", 2);
                if (!parts[0].trim().isEmpty()) {
                    count++;
                }
            }
            if (count > 0) {
                return count;
            }
        }
        return Math.max(0, session.getExerciseCount());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
