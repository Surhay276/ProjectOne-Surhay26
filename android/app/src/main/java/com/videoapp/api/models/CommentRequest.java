package com.videoapp.api.models;

import com.google.gson.annotations.SerializedName;

public class CommentRequest {
    @SerializedName("content") public String content;

    public CommentRequest(String content) {
        this.content = content;
    }
}
