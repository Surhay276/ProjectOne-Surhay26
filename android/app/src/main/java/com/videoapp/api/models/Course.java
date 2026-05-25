package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class Course {
    @SerializedName("id") public long id;
    @SerializedName("title") public String title;
    @SerializedName("description") public String description;
    @SerializedName("videoCount") public int videoCount;
    @SerializedName("createdAt") public String createdAt;
}
