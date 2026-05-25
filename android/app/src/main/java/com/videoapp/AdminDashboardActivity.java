package com.videoapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.videoapp.adapters.UserAdapter;
import com.videoapp.api.ApiClient;
import com.videoapp.api.ApiService;
import com.videoapp.api.models.Course;
import com.videoapp.api.models.User;
import com.videoapp.databinding.ActivityAdminDashboardBinding;
import com.videoapp.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminDashboardActivity extends AppCompatActivity implements UserAdapter.OnUserDeleteListener {

    private ActivityAdminDashboardBinding binding;
    private SessionManager sessionManager;
    private ApiService apiService;
    private UserAdapter userAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        apiService = ApiClient.getService(this);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.admin_dashboard);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        userAdapter = new UserAdapter(new ArrayList<>(), this);
        binding.recyclerViewStudents.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewStudents.setAdapter(userAdapter);

        binding.fabAddStudent.setOnClickListener(v -> {
            startActivity(new Intent(this, CreateStudentActivity.class));
        });

        loadUsers();
        loadStats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUsers();
    }

    private void loadUsers() {
        apiService.getUsers().enqueue(new Callback<List<User>>() {
            @Override
            public void onResponse(Call<List<User>> call, Response<List<User>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<User> students = new ArrayList<>();
                    for (User user : response.body()) {
                        if ("STUDENT".equals(user.role)) {
                            students.add(user);
                        }
                    }
                    userAdapter.updateUsers(students);
                    binding.tvStudentCount.setText(String.valueOf(students.size()));
                    binding.tvEmptyStudents.setVisibility(students.isEmpty() ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void onFailure(Call<List<User>> call, Throwable t) {
                Toast.makeText(AdminDashboardActivity.this,
                        R.string.error_network, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadStats() {
        apiService.getCourses().enqueue(new Callback<List<Course>>() {
            @Override
            public void onResponse(Call<List<Course>> call, Response<List<Course>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    binding.tvCourseCount.setText(String.valueOf(response.body().size()));
                }
            }

            @Override
            public void onFailure(Call<List<Course>> call, Throwable t) {
                // Silently fail
            }
        });
    }

    @Override
    public void onDeleteUser(User user) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_student)
                .setMessage(getString(R.string.delete_student_confirm, user.username))
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteUser(user))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteUser(User user) {
        apiService.deleteUser(user.id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    loadUsers();
                    Toast.makeText(AdminDashboardActivity.this,
                            R.string.student_deleted_success, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(AdminDashboardActivity.this,
                            R.string.error_deleting_student, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(AdminDashboardActivity.this,
                        R.string.error_network, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
