package com.videoapp.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.videoapp.api.models.Course;
import com.videoapp.databinding.CardCourseBinding;

import java.util.List;

public class CourseAdapter extends RecyclerView.Adapter<CourseAdapter.CourseViewHolder> {

    private List<Course> courses;
    private final OnCourseClickListener listener;

    public interface OnCourseClickListener {
        void onCourseClick(Course course);
    }

    public CourseAdapter(List<Course> courses, OnCourseClickListener listener) {
        this.courses = courses;
        this.listener = listener;
    }

    public void updateCourses(List<Course> newCourses) {
        this.courses = newCourses;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        CardCourseBinding binding = CardCourseBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CourseViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CourseViewHolder holder, int position) {
        holder.bind(courses.get(position));
    }

    @Override
    public int getItemCount() {
        return courses.size();
    }

    class CourseViewHolder extends RecyclerView.ViewHolder {
        private final CardCourseBinding binding;

        CourseViewHolder(CardCourseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Course course) {
            binding.tvCourseTitle.setText(course.title);
            if (course.description != null && !course.description.isEmpty()) {
                binding.tvCourseDescription.setText(course.description);
                binding.tvCourseDescription.setVisibility(android.view.View.VISIBLE);
            } else {
                binding.tvCourseDescription.setVisibility(android.view.View.GONE);
            }
            binding.chipVideoCount.setText(String.valueOf(course.videoCount));
            binding.getRoot().setOnClickListener(v -> listener.onCourseClick(course));
        }
    }
}
