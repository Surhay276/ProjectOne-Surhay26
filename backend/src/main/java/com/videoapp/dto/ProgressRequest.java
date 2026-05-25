package com.videoapp.dto;

import lombok.Data;

@Data
public class ProgressRequest {
    private Long watchedSeconds;
    private boolean completed;
}
