package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class User {
    @SerializedName("id") public long id;
    @SerializedName("username") public String username;
    @SerializedName("email") public String email;
    @SerializedName("role") public String role;
    @SerializedName("createdAt") public String createdAt;
}
