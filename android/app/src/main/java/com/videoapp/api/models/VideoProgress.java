package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class VideoProgress {
    @SerializedName("watchedSeconds") public long watchedSeconds;
    @SerializedName("completed") public boolean completed;
}
