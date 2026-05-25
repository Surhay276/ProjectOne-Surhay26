package com.videoapp;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.videoapp.api.ApiClient;
import com.videoapp.api.ApiService;
import com.videoapp.api.models.CreateUserRequest;
import com.videoapp.api.models.User;
import com.videoapp.databinding.ActivityCreateStudentBinding;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateStudentActivity extends AppCompatActivity {

    private ActivityCreateStudentBinding binding;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateStudentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        apiService = ApiClient.getService(this);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.add_student);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        binding.btnCreateStudent.setOnClickListener(v -> validateAndCreate());
    }

    private void validateAndCreate() {
        String username = binding.etUsername.getText() != null
                ? binding.etUsername.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString() : "";

        binding.tilUsername.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);

        boolean valid = true;

        if (username.isEmpty()) {
            binding.tilUsername.setError(getString(R.string.error_username_required));
            valid = false;
        }
        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.error_email_required));
            valid = false;
        }
        if (password.isEmpty()) {
            binding.tilPassword.setError(getString(R.string.error_password_required));
            valid = false;
        }
        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.setError(getString(R.string.error_confirm_password_required));
            valid = false;
        } else if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError(getString(R.string.error_passwords_dont_match));
            valid = false;
        }

        if (!valid) return;

        createStudent(username, email, password);
    }

    private void createStudent(String username, String email, String password) {
        binding.btnCreateStudent.setEnabled(false);
        CreateUserRequest request = new CreateUserRequest(username, email, password);

        apiService.createUser(request).enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                binding.btnCreateStudent.setEnabled(true);
                if (response.isSuccessful()) {
                    Toast.makeText(CreateStudentActivity.this,
                            R.string.student_created_success, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else if (response.code() == 409) {
                    binding.tilUsername.setError(getString(R.string.error_username_taken));
                } else {
                    Toast.makeText(CreateStudentActivity.this,
                            R.string.error_creating_student, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<User> call, Throwable t) {
                binding.btnCreateStudent.setEnabled(true);
                Toast.makeText(CreateStudentActivity.this,
                        R.string.error_network, Toast.LENGTH_LONG).show();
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
