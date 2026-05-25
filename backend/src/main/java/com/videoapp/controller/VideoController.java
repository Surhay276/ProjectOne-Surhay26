package com.videoapp.controller;

import com.videoapp.dto.CommentDto;
import com.videoapp.dto.CommentRequest;
import com.videoapp.dto.ProgressRequest;
import com.videoapp.dto.VideoDto;
import com.videoapp.service.CommentService;
import com.videoapp.service.ProgressService;
import com.videoapp.service.VideoService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    @Autowired
    private VideoService videoService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private ProgressService progressService;

    @GetMapping("/{id}")
    public ResponseEntity<VideoDto> getVideoById(@PathVariable Long id) {
        return ResponseEntity.ok(videoService.getVideoById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VideoDto> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("courseId") Long courseId) {
        VideoDto created = videoService.uploadVideo(file, title, description, courseId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}/stream")
    public void streamVideo(
            @PathVariable Long id,
            @RequestHeader(value = "Range", required = false) String rangeHeader,
            HttpServletResponse response) {
        videoService.streamVideo(id, rangeHeader, response);
    }

    @GetMapping("/{id}/comments")
    public ResponseEntity<List<CommentDto>> getComments(@PathVariable Long id) {
        return ResponseEntity.ok(commentService.getCommentsByVideoId(id));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentDto> addComment(
            @PathVariable Long id,
            @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        CommentDto comment = commentService.addComment(id, request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }

    @GetMapping("/{id}/progress")
    public ResponseEntity<ProgressRequest> getProgress(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(progressService.getProgress(id, userDetails.getUsername()));
    }

    @PutMapping("/{id}/progress")
    public ResponseEntity<ProgressRequest> updateProgress(
            @PathVariable Long id,
            @RequestBody ProgressRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(progressService.updateProgress(id, request, userDetails.getUsername()));
    }
}
