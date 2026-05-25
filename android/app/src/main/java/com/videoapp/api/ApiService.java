package com.videoapp.api;

import com.videoapp.api.models.Comment;
import com.videoapp.api.models.CommentRequest;
import com.videoapp.api.models.Course;
import com.videoapp.api.models.CourseRequest;
import com.videoapp.api.models.CreateUserRequest;
import com.videoapp.api.models.LoginRequest;
import com.videoapp.api.models.LoginResponse;
import com.videoapp.api.models.User;
import com.videoapp.api.models.Video;
import com.videoapp.api.models.VideoProgress;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;

public interface ApiService {

    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("api/courses")
    Call<List<Course>> getCourses();

    @POST("api/courses")
    Call<Course> createCourse(@Body CourseRequest request);

    @GET("api/courses/{id}/videos")
    Call<List<Video>> getVideosForCourse(@Path("id") long courseId);

    @GET("api/videos/{id}")
    Call<Video> getVideo(@Path("id") long videoId);

    @Multipart
    @POST("api/videos")
    Call<Video> uploadVideo(
            @Part MultipartBody.Part file,
            @Part("title") RequestBody title,
            @Part("description") RequestBody description,
            @Part("courseId") RequestBody courseId
    );

    @GET("api/videos/{id}/comments")
    Call<List<Comment>> getComments(@Path("id") long videoId);

    @POST("api/videos/{id}/comments")
    Call<Comment> addComment(@Path("id") long videoId, @Body CommentRequest request);

    @GET("api/videos/{id}/progress")
    Call<VideoProgress> getProgress(@Path("id") long videoId);

    @PUT("api/videos/{id}/progress")
    Call<VideoProgress> updateProgress(@Path("id") long videoId, @Body VideoProgress progress);

    @GET("api/admin/users")
    Call<List<User>> getUsers();

    @POST("api/admin/users")
    Call<User> createUser(@Body CreateUserRequest request);

    @DELETE("api/admin/users/{id}")
    Call<Void> deleteUser(@Path("id") long userId);
}
