package com.videoapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoDto {
    private Long id;
    private String title;
    private String description;
    private Long courseId;
    private String courseName;
    private Long fileSize;
    private String contentType;
    private LocalDateTime uploadedAt;
}
