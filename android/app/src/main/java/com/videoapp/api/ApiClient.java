package com.videoapp.api;

import android.content.Context;

import com.videoapp.utils.SessionManager;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static String BASE_URL = "http://10.0.2.2:8080/";
    private static Retrofit retrofit = null;
    private static String authToken = null;

    public static void setBaseUrl(String url) {
        BASE_URL = url;
        retrofit = null;
    }

    public static ApiClient getInstance(Context context) {
        if (context != null) {
            SessionManager sessionManager = new SessionManager(context);
            authToken = sessionManager.getToken();
        }
        return new ApiClient();
    }

    public static Retrofit getRetrofit(Context context) {
        if (context != null) {
            SessionManager sessionManager = new SessionManager(context);
            authToken = sessionManager.getToken();
        }

        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        httpClient.addInterceptor(loggingInterceptor);
        httpClient.addInterceptor(chain -> {
            Request original = chain.request();
            Request.Builder requestBuilder = original.newBuilder();
            if (authToken != null && !authToken.isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + authToken);
            }
            requestBuilder.method(original.method(), original.body());
            return chain.proceed(requestBuilder.build());
        });

        OkHttpClient client = httpClient.build();

        retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build();

        return retrofit;
    }

    public static ApiService getService(Context context) {
        return getRetrofit(context).create(ApiService.class);
    }

    public static OkHttpClient getOkHttpClient(Context context) {
        if (context != null) {
            SessionManager sessionManager = new SessionManager(context);
            authToken = sessionManager.getToken();
        }

        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        httpClient.addInterceptor(chain -> {
            Request original = chain.request();
            Request.Builder requestBuilder = original.newBuilder();
            if (authToken != null && !authToken.isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + authToken);
            }
            requestBuilder.method(original.method(), original.body());
            return chain.proceed(requestBuilder.build());
        });

        return httpClient.build();
    }
}
