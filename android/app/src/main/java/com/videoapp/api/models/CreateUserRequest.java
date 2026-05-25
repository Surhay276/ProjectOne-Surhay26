package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class CreateUserRequest {
    @SerializedName("username") public String username;
    @SerializedName("email") public String email;
    @SerializedName("password") public String password;
    @SerializedName("role") public String role;

    public CreateUserRequest(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = "STUDENT";
    }
}
