package com.bilalahmad.repup.dialog;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bilalahmad.repup.database.WorkoutSession;
import com.bilalahmad.repup.databinding.BottomSheetSessionDetailBinding;
import com.bilalahmad.repup.databinding.ItemSessionExerciseDetailBinding;
import com.bilalahmad.repup.databinding.ItemSessionSetRowBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SessionDetailBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_PLAN = "arg_plan";
    private static final String ARG_EX_COUNT = "arg_ex_count";
    private static final String ARG_DURATION = "arg_duration";
    private static final String ARG_TIMESTAMP = "arg_timestamp";
    private static final String ARG_BREAKDOWN = "arg_breakdown";

    private BottomSheetSessionDetailBinding binding;

    public static SessionDetailBottomSheet newInstance(WorkoutSession session) {
        SessionDetailBottomSheet sheet = new SessionDetailBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, session.getWorkoutTitle());
        args.putString(ARG_PLAN, session.getMuscleGroup());
        args.putInt(ARG_EX_COUNT, session.getExerciseCount());
        args.putInt(ARG_DURATION, session.getDurationMinutes());
        args.putLong(ARG_TIMESTAMP, session.getTimestamp());
        args.putString(ARG_BREAKDOWN, session.getSetsBreakdown());
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetSessionDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnClose.setOnClickListener(v -> dismiss());

        Bundle args = getArguments();
        if (args == null) return;

        String title = args.getString(ARG_TITLE, "Workout");
        String planName = args.getString(ARG_PLAN, "Push / Pull / Legs");
        int durationMin = args.getInt(ARG_DURATION, 45);
        long timestamp = args.getLong(ARG_TIMESTAMP, System.currentTimeMillis());
        String breakdown = args.getString(ARG_BREAKDOWN, "");

        String formattedDate = new SimpleDateFormat("MMMM d, yyyy", Locale.US).format(new Date(timestamp));
        binding.tvSessionSubtitle.setText(title);
        binding.tvSessionMeta.setText(formattedDate + " · " + durationMin + " min");

        List<ParsedExercise> parsedExercises = parseBreakdownOrFallback(
                breakdown, planName, title, args.getInt(ARG_EX_COUNT, 5)
        );

        int totalSets = 0;
        int totalReps = 0;
        binding.layoutExerciseDetailsContainer.removeAllViews();

        for (ParsedExercise ex : parsedExercises) {
            List<Integer> currentSets = ex.repsList;
            List<Integer> prevSets = buildBaselinePreviousSets(currentSets.size());

            int exCurrentSum = 0;
            int exPrevSum = 0;
            for (int r : currentSets) exCurrentSum += r;
            for (int r : prevSets) exPrevSum += r;

            totalSets += currentSets.size();
            totalReps += exCurrentSum;

            ItemSessionExerciseDetailBinding cardBinding = ItemSessionExerciseDetailBinding.inflate(
                    getLayoutInflater(), binding.layoutExerciseDetailsContainer, false
            );

            cardBinding.tvDetailExerciseName.setText(ex.name);
            cardBinding.layoutSetRows.removeAllViews();

            for (int s = 0; s < currentSets.size(); s++) {
                ItemSessionSetRowBinding rowBinding = ItemSessionSetRowBinding.inflate(
                        getLayoutInflater(), cardBinding.layoutSetRows, false
                );
                rowBinding.tvSetLabel.setText("Set " + (s + 1));
                rowBinding.tvSetRepsValue.setText(String.valueOf(currentSets.get(s)));

                cardBinding.layoutSetRows.addView(rowBinding.getRoot());

                if (s < currentSets.size() - 1) {
                    View divider = new View(requireContext());
                    divider.setLayoutParams(new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, 1
                    ));
                    divider.setBackgroundColor(0xFFE5E7EB);
                    cardBinding.layoutSetRows.addView(divider);
                }
            }

            cardBinding.chartSetReps.setSeriesData(currentSets, prevSets);
            cardBinding.tvPreviousSummary.setText("Previous: " + joinReps(prevSets) + " reps");

            int delta = exCurrentSum - exPrevSum;
            if (delta >= 0) {
                cardBinding.tvRepsDelta.setText("+" + delta + " total reps");
                cardBinding.tvRepsDelta.setTextColor(0xFF15803D);
            } else {
                cardBinding.tvRepsDelta.setText(delta + " total reps");
                cardBinding.tvRepsDelta.setTextColor(0xFFB91C1C);
            }

            binding.layoutExerciseDetailsContainer.addView(cardBinding.getRoot());
        }

        binding.tvSummaryExercises.setText(String.valueOf(parsedExercises.size()));
        binding.tvSummarySets.setText(String.valueOf(totalSets));
        binding.tvSummaryTotalReps.setText(String.valueOf(totalReps));
    }

    private static class ParsedExercise {
        final String name;
        final List<Integer> repsList;

        ParsedExercise(String name, List<Integer> repsList) {
            this.name = name;
            this.repsList = repsList;
        }
    }

    private List<ParsedExercise> parseBreakdownOrFallback(String breakdown, String planName, String title, int fallbackCount) {
        List<ParsedExercise> list = new ArrayList<>();

        if (breakdown != null && !breakdown.trim().isEmpty()) {
            String[] exerciseBlocks = breakdown.split("\\|");
            for (String block : exerciseBlocks) {
                String[] parts = block.split(":", 2);
                String exName = parts[0].trim();
                if (exName.isEmpty()) continue;

                List<Integer> reps = new ArrayList<>();
                if (parts.length == 2 && !parts[1].trim().isEmpty()) {
                    String[] rawReps = parts[1].split(",");
                    for (String r : rawReps) {
                        try {
                            reps.add(Integer.parseInt(r.trim()));
                        } catch (NumberFormatException ignored) {
                            reps.add(0);
                        }
                    }
                }
                if (reps.isEmpty()) {
                    reps.add(0);
                }
                list.add(new ParsedExercise(exName, reps));
            }
            if (!list.isEmpty()) {
                return list;
            }
        }

        for (String exName : resolveExercisesForSession(planName, title, fallbackCount)) {
            list.add(new ParsedExercise(exName, new ArrayList<>(Arrays.asList(0, 0, 0))));
        }
        return list;
    }

    private List<Integer> buildBaselinePreviousSets(int setCount) {
        List<Integer> prev = new ArrayList<>();
        for (int i = 0; i < setCount; i++) {
            prev.add(0);
        }
        return prev;
    }

    private List<String> resolveExercisesForSession(String planName, String title, int fallbackCount) {
        List<String> result = new ArrayList<>();
        String dayKey = extractDayKey(title);

        Context ctx = getContext();
        if (ctx != null) {
            SharedPreferences prefs = ctx.getSharedPreferences("RepUpPrefs", Context.MODE_PRIVATE);
            String customData = prefs.getString(planName + "_" + dayKey, "");
            if (customData != null && !customData.trim().isEmpty()) {
                for (String raw : customData.split(";")) {
                    if (!raw.trim().isEmpty()) result.add(raw.trim());
                }
                return result;
            }
        }

        String rawList = "";
        if ("Push / Pull / Legs".equals(planName)) {
            if ("TUE".equals(dayKey) || "FRI".equals(dayKey)) {
                rawList = "Pull-up;Barbell row;Lat pulldown;Face pull;Dumbbell curl";
            } else if ("WED".equals(dayKey) || "SAT".equals(dayKey)) {
                rawList = "Barbell squat;Leg press;Romanian deadlift;Leg extension;Calf raise";
            } else {
                rawList = "Barbell bench press;Incline dumbbell press;Overhead press;Lateral raise;Triceps pushdown";
            }
        } else if ("Full Body Foundation".equals(planName)) {
            rawList = "Goblet squat;Push-up;Dumbbell row;Plank;Lunges";
        } else if ("Upper / Lower Split".equals(planName)) {
            if ("TUE".equals(dayKey) || "FRI".equals(dayKey)) {
                rawList = "Squat;Deadlift;Leg curl;Calf raise";
            } else {
                rawList = "Bench press;Overhead press;Barbell row;Lat pulldown";
            }
        }

        if (!rawList.isEmpty()) {
            for (String raw : rawList.split(";")) {
                if (!raw.trim().isEmpty()) result.add(raw.trim());
            }
        } else {
            int count = Math.max(1, fallbackCount);
            for (int i = 1; i <= count; i++) {
                result.add("Exercise " + i);
            }
        }
        return result;
    }

    private String extractDayKey(String title) {
        String upper = title.toUpperCase(Locale.US);
        for (String d : new String[]{"MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"}) {
            if (upper.endsWith(d) || upper.contains("· " + d) || upper.contains("- " + d)) {
                return d;
            }
        }
        return "MON";
    }

    private String joinReps(List<Integer> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(" / ");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}