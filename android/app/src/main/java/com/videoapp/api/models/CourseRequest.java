package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class CourseRequest {
    @SerializedName("title") public String title;
    @SerializedName("description") public String description;

    public CourseRequest(String title, String description) {
        this.title = title;
        this.description = description;
    }
}
