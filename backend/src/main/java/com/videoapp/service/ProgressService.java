package com.videoapp.service;

import com.videoapp.dto.ProgressRequest;
import com.videoapp.entity.User;
import com.videoapp.entity.Video;
import com.videoapp.entity.VideoProgress;
import com.videoapp.repository.UserRepository;
import com.videoapp.repository.VideoProgressRepository;
import com.videoapp.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProgressService {

    @Autowired
    private VideoProgressRepository progressRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private UserRepository userRepository;

    public ProgressRequest getProgress(Long videoId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + username));

        if (!videoRepository.existsById(videoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found with id: " + videoId);
        }

        VideoProgress progress = progressRepository
                .findByUserIdAndVideoId(user.getId(), videoId)
                .orElse(null);

        if (progress == null) {
            ProgressRequest empty = new ProgressRequest();
            empty.setWatchedSeconds(0L);
            empty.setCompleted(false);
            return empty;
        }

        ProgressRequest dto = new ProgressRequest();
        dto.setWatchedSeconds(progress.getWatchedSeconds());
        dto.setCompleted(progress.isCompleted());
        return dto;
    }

    @Transactional
    public ProgressRequest updateProgress(Long videoId, ProgressRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + username));

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found with id: " + videoId));

        // Upsert pattern: find existing or create new
        VideoProgress progress = progressRepository
                .findByUserIdAndVideoId(user.getId(), videoId)
                .orElse(VideoProgress.builder()
                        .user(user)
                        .video(video)
                        .build());

        progress.setWatchedSeconds(request.getWatchedSeconds());
        progress.setCompleted(request.isCompleted());

        VideoProgress saved = progressRepository.save(progress);

        ProgressRequest result = new ProgressRequest();
        result.setWatchedSeconds(saved.getWatchedSeconds());
        result.setCompleted(saved.isCompleted());
        return result;
    }
}
