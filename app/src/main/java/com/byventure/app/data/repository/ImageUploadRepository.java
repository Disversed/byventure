package com.byventure.app.data.repository;

import android.content.Context;
import android.net.Uri;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.response.UploadResponse;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public final class ImageUploadRepository {

    private final Context context;
    private final ByVentureApi api;

    public ImageUploadRepository(Context context) {
        this.context = context.getApplicationContext();
        this.api = ApiClient.get(context).api();
    }

    public void uploadImage(Uri uri, ApiCallback<String> callback) {
        try {
            byte[] bytes = readBytes(uri);
            String mime = context.getContentResolver().getType(uri);
            MediaType mediaType = MediaType.parse(mime == null ? "image/jpeg" : mime);
            MultipartBody.Part file = MultipartBody.Part.createFormData(
                    "file",
                    "photo.jpg",
                    RequestBody.create(mediaType, bytes)
            );
            ApiCalls.enqueue(api.uploadImage(file), new ApiCallback<UploadResponse>() {
                @Override
                public void onSuccess(UploadResponse data) {
                    callback.onSuccess(data.getUrl());
                }

                @Override
                public void onError(ApiError error) {
                    callback.onError(error);
                }
            });
        } catch (Exception e) {
            callback.onError(ApiError.local("Ошибка загрузки фото"));
        }
    }

    public void uploadImages(List<Uri> uris, ApiCallback<List<String>> callback) {
        uploadNext(uris, new ArrayList<>(), 0, callback);
    }

    private void uploadNext(List<Uri> uris, List<String> urls, int index,
                            ApiCallback<List<String>> callback) {
        if (index >= uris.size()) {
            callback.onSuccess(urls);
            return;
        }
        uploadImage(uris.get(index), new ApiCallback<String>() {
            @Override
            public void onSuccess(String data) {
                urls.add(data);
                uploadNext(uris, urls, index + 1, callback);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    private byte[] readBytes(Uri uri) throws Exception {
        InputStream input = context.getContentResolver().openInputStream(uri);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        input.close();
        return output.toByteArray();
    }
}
