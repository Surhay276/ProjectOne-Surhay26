package com.videoapp.service;

import com.videoapp.dto.VideoDto;
import com.videoapp.entity.Course;
import com.videoapp.entity.Video;
import com.videoapp.repository.CourseRepository;
import com.videoapp.repository.VideoRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class VideoService {

    @Value("${app.video-storage-path}")
    private String storageDir;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private CourseRepository courseRepository;

    public VideoDto uploadVideo(MultipartFile file, String title, String description, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found with id: " + courseId));

        // Create storage directory if it doesn't exist
        Path storagePath = Paths.get(storageDir);
        if (!Files.exists(storagePath)) {
            try {
                Files.createDirectories(storagePath);
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not create storage directory");
            }
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename() != null
                ? file.getOriginalFilename()
                : "video.mp4";
        String storedFilename = UUID.randomUUID().toString() + "-" + originalFilename;
        Path filePath = storagePath.resolve(storedFilename);

        try {
            file.transferTo(filePath.toFile());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save file: " + e.getMessage());
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "video/mp4";

        Video video = Video.builder()
                .title(title)
                .description(description)
                .filename(storedFilename)
                .filePath(filePath.toAbsolutePath().toString())
                .fileSize(file.getSize())
                .contentType(contentType)
                .course(course)
                .build();

        Video saved = videoRepository.save(video);
        return mapToDto(saved);
    }

    public void streamVideo(Long videoId, String rangeHeader, HttpServletResponse response) {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found with id: " + videoId));

        File file = new File(video.getFilePath());
        if (!file.exists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Video file not found on disk");
        }

        long fileSize = file.length();
        String contentType = video.getContentType() != null ? video.getContentType() : "video/mp4";

        response.setContentType(contentType);
        response.setHeader("Accept-Ranges", "bytes");

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            if (rangeHeader == null || rangeHeader.isEmpty()) {
                // No range: serve full file
                response.setStatus(HttpServletResponse.SC_OK);
                response.setHeader("Content-Length", String.valueOf(fileSize));
                streamBytes(raf, 0, fileSize - 1, response.getOutputStream());
            } else {
                // Parse Range header: "bytes=start-end"
                String range = rangeHeader.replace("bytes=", "").trim();
                String[] parts = range.split("-");

                long start;
                long end;

                try {
                    start = Long.parseLong(parts[0].trim());
                    if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                        end = Long.parseLong(parts[1].trim());
                    } else {
                        // Default: serve up to 1MB chunk, or remaining bytes
                        end = Math.min(start + (1024 * 1024) - 1, fileSize - 1);
                    }
                } catch (NumberFormatException e) {
                    response.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
                    response.setHeader("Content-Range", "bytes */" + fileSize);
                    return;
                }

                // Validate range
                if (start < 0 || end >= fileSize || start > end) {
                    response.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
                    response.setHeader("Content-Range", "bytes */" + fileSize);
                    return;
                }

                long contentLength = end - start + 1;
                response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
                response.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileSize);
                response.setHeader("Content-Length", String.valueOf(contentLength));

                streamBytes(raf, start, end, response.getOutputStream());
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error streaming video: " + e.getMessage());
        }
    }

    private void streamBytes(RandomAccessFile raf, long start, long end, OutputStream out) throws IOException {
        raf.seek(start);
        long remaining = end - start + 1;
        byte[] buffer = new byte[65536]; // 64KB buffer
        while (remaining > 0) {
            int bytesRead = raf.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (bytesRead == -1) break;
            out.write(buffer, 0, bytesRead);
            remaining -= bytesRead;
        }
        out.flush();
    }

    public VideoDto getVideoById(Long id) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found with id: " + id));
        return mapToDto(video);
    }

    public List<VideoDto> getVideosByCourseId(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found with id: " + courseId);
        }
        return videoRepository.findByCourseId(courseId)
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public VideoDto mapToDto(Video video) {
        return VideoDto.builder()
                .id(video.getId())
                .title(video.getTitle())
                .description(video.getDescription())
                .courseId(video.getCourse() != null ? video.getCourse().getId() : null)
                .courseName(video.getCourse() != null ? video.getCourse().getTitle() : null)
                .fileSize(video.getFileSize())
                .contentType(video.getContentType())
                .uploadedAt(video.getUploadedAt())
                .build();
    }
}
