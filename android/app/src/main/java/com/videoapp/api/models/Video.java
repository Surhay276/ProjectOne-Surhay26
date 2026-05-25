package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class Video {
    @SerializedName("id") public long id;
    @SerializedName("title") public String title;
    @SerializedName("description") public String description;
    @SerializedName("courseId") public long courseId;
    @SerializedName("courseName") public String courseName;
    @SerializedName("fileSize") public long fileSize;
    @SerializedName("contentType") public String contentType;
    @SerializedName("uploadedAt") public String uploadedAt;
}
