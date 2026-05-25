package com.videoapp.service;

import com.videoapp.dto.CommentDto;
import com.videoapp.dto.CommentRequest;
import com.videoapp.entity.Comment;
import com.videoapp.entity.User;
import com.videoapp.entity.Video;
import com.videoapp.repository.CommentRepository;
import com.videoapp.repository.UserRepository;
import com.videoapp.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private UserRepository userRepository;

    public List<CommentDto> getCommentsByVideoId(Long videoId) {
        if (!videoRepository.existsById(videoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found with id: " + videoId);
        }
        return commentRepository.findByVideoIdOrderByCreatedAtDesc(videoId)
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public CommentDto addComment(Long videoId, CommentRequest request, String username) {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found with id: " + videoId));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + username));

        Comment comment = Comment.builder()
                .content(request.getContent())
                .video(video)
                .user(user)
                .build();

        Comment saved = commentRepository.save(comment);
        return mapToDto(saved);
    }

    public CommentDto mapToDto(Comment comment) {
        return CommentDto.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .username(comment.getUser() != null ? comment.getUser().getUsername() : null)
                .createdAt(comment.getCreatedAt())
                .build();
    }
}
