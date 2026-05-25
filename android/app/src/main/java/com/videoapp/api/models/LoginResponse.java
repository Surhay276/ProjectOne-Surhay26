package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    @SerializedName("token") public String token;
    @SerializedName("role") public String role;
    @SerializedName("userId") public long userId;
    @SerializedName("username") public String username;
}
