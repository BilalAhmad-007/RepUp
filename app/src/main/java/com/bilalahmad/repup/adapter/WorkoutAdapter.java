package com.bilalahmad.repup.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bilalahmad.repup.R;
import com.bilalahmad.repup.database.WorkoutSession;
import com.bilalahmad.repup.databinding.ItemWorkoutJournalBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WorkoutAdapter extends RecyclerView.Adapter<WorkoutAdapter.WorkoutViewHolder>{
    private List<WorkoutSession> workoutList = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());

    @NonNull
    @Override
    public WorkoutViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemWorkoutJournalBinding binding = ItemWorkoutJournalBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new WorkoutViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull WorkoutViewHolder holder, int position) {
        WorkoutSession currentSession = workoutList.get(position);
        holder.bind(currentSession);

        holder.binding.btnViewWorkout.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && viewWorkoutClickListener != null) {
                viewWorkoutClickListener.onViewWorkoutClick(workoutList.get(pos));
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && longClickListener != null) {
                longClickListener.onItemLongClick(workoutList.get(pos));
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return workoutList.size();
    }

    public void setWorkouts(List<WorkoutSession> workouts) {
        this.workoutList = workouts;
        notifyDataSetChanged();
    }

    class WorkoutViewHolder extends RecyclerView.ViewHolder {
        private final ItemWorkoutJournalBinding binding;

        public WorkoutViewHolder(@NonNull ItemWorkoutJournalBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(WorkoutSession session) {
            binding.tvWorkoutTitle.setText(session.getWorkoutTitle());
            binding.tvWorkoutDate.setText(dateFormat.format(new Date(session.getTimestamp())));

            int exerciseCount = resolveExerciseCount(session);
            String durationText = formatDuration(session.getDurationMinutes());

            binding.tvDuration.setText("Duration · " + durationText);
            binding.tvExerciseCount.setText(exerciseCount + (exerciseCount == 1 ? " exercise" : " exercises"));
        }
    }
    public interface OnItemLongClickListener {
        void onItemLongClick(WorkoutSession session);
    }
    private OnItemLongClickListener longClickListener;
    public void setOnItemLongClickListener(OnItemLongClickListener listener){
        this.longClickListener=listener;
    }

    public interface OnViewWorkoutClickListener {
        void onViewWorkoutClick(WorkoutSession session);
    }

    private OnViewWorkoutClickListener viewWorkoutClickListener;

    public void setOnViewWorkoutClickListener(OnViewWorkoutClickListener listener) {
        this.viewWorkoutClickListener = listener;
    }

    private int resolveExerciseCount(WorkoutSession session) {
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

    private String formatDuration(int minutes) {
        int safeMin = Math.max(0, minutes);
        if (safeMin < 60) {
            return safeMin + " min";
        }
        int hrs = safeMin / 60;
        int remMin = safeMin % 60;
        return remMin == 0 ? (hrs + " hr") : (hrs + " hr " + remMin + " min");
    }

}
