package com.videoapp.service;

import com.videoapp.dto.CourseDto;
import com.videoapp.dto.CourseRequest;
import com.videoapp.entity.Course;
import com.videoapp.repository.CourseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    public List<CourseDto> getAllCourses() {
        return courseRepository.findAll()
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public CourseDto getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found with id: " + id));
        return mapToDto(course);
    }

    public CourseDto createCourse(CourseRequest request) {
        Course course = Course.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .build();
        Course saved = courseRepository.save(course);
        return mapToDto(saved);
    }

    public CourseDto mapToDto(Course course) {
        return CourseDto.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .videoCount(course.getVideos() != null ? course.getVideos().size() : 0)
                .createdAt(course.getCreatedAt())
                .build();
    }
}
