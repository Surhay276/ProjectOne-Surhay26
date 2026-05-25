package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class Comment {
    @SerializedName("id") public long id;
    @SerializedName("content") public String content;
    @SerializedName("username") public String username;
    @SerializedName("createdAt") public String createdAt;
}
