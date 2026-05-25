package com.videoapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.videoapp.adapters.CourseAdapter;
import com.videoapp.api.ApiClient;
import com.videoapp.api.ApiService;
import com.videoapp.api.models.Course;
import com.videoapp.api.models.CourseRequest;
import com.videoapp.databinding.ActivityCourseListBinding;
import com.videoapp.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CourseListActivity extends AppCompatActivity implements CourseAdapter.OnCourseClickListener {

    private ActivityCourseListBinding binding;
    private SessionManager sessionManager;
    private CourseAdapter courseAdapter;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCourseListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        apiService = ApiClient.getService(this);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.courses_title);
        }

        courseAdapter = new CourseAdapter(new ArrayList<>(), this);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(courseAdapter);

        binding.swipeRefreshLayout.setOnRefreshListener(this::loadCourses);
        binding.swipeRefreshLayout.setColorSchemeResources(R.color.primary);

        if (sessionManager.isAdmin()) {
            binding.fabAddCourse.setVisibility(View.VISIBLE);
            binding.fabAddCourse.setOnClickListener(v -> showCreateCourseDialog());
        } else {
            binding.fabAddCourse.setVisibility(View.GONE);
        }

        loadCourses();
    }

    private void loadCourses() {
        binding.swipeRefreshLayout.setRefreshing(true);
        apiService.getCourses().enqueue(new Callback<List<Course>>() {
            @Override
            public void onResponse(Call<List<Course>> call, Response<List<Course>> response) {
                binding.swipeRefreshLayout.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    courseAdapter.updateCourses(response.body());
                    binding.tvEmpty.setVisibility(response.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else if (response.code() == 401) {
                    handleUnauthorized();
                } else {
                    showError(getString(R.string.error_loading_courses));
                }
            }

            @Override
            public void onFailure(Call<List<Course>> call, Throwable t) {
                binding.swipeRefreshLayout.setRefreshing(false);
                showError(getString(R.string.error_network));
            }
        });
    }

    private void showCreateCourseDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_create_course, null);
        TextInputEditText etTitle = dialogView.findViewById(R.id.et_course_title);
        TextInputEditText etDescription = dialogView.findViewById(R.id.et_course_description);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.create_course)
                .setView(dialogView)
                .setPositiveButton(R.string.create, (dialog, which) -> {
                    String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
                    if (!title.isEmpty()) {
                        createCourse(title, description);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void createCourse(String title, String description) {
        CourseRequest request = new CourseRequest(title, description);
        apiService.createCourse(request).enqueue(new Callback<Course>() {
            @Override
            public void onResponse(Call<Course> call, Response<Course> response) {
                if (response.isSuccessful()) {
                    loadCourses();
                    Toast.makeText(CourseListActivity.this,
                            R.string.course_created_success, Toast.LENGTH_SHORT).show();
                } else {
                    showError(getString(R.string.error_creating_course));
                }
            }

            @Override
            public void onFailure(Call<Course> call, Throwable t) {
                showError(getString(R.string.error_network));
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_course_list, menu);
        MenuItem adminItem = menu.findItem(R.id.action_admin_dashboard);
        if (adminItem != null) {
            adminItem.setVisible(sessionManager.isAdmin());
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_logout) {
            logout();
            return true;
        } else if (id == R.id.action_admin_dashboard) {
            startActivity(new Intent(this, AdminDashboardActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onCourseClick(Course course) {
        Intent intent = new Intent(this, VideoListActivity.class);
        intent.putExtra("courseId", course.id);
        intent.putExtra("courseTitle", course.title);
        startActivity(intent);
    }

    private void logout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void handleUnauthorized() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
