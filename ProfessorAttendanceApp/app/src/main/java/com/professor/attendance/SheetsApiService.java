package com.professor.attendance;

import android.content.Context;
import android.widget.Toast;

import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.util.List;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public class SheetsApiService {
    
    private static final String BASE_URL = "https://sheets.googleapis.com/v4/";
    private static SheetsApi instance;
    
    public interface SheetsApi {
        @GET("spreadsheets/{spreadsheetId}/values/{range}")
        Call<SheetValuesResponse> getValues(
                @Path("spreadsheetId") String spreadsheetId,
                @Path("range") String range,
                @Query("majorDimension") String majorDimension
        );
        
        @POST("spreadsheets/{spreadsheetId}/values/{range}")
        Call<UpdateValuesResponse> updateValues(
                @Path("spreadsheetId") String spreadsheetId,
                @Path("range") String range,
                @Body ValueRange body
        );
        
        @POST("spreadsheets/{spreadsheetId}/values:batchUpdate")
        Call<BatchUpdateResponse> batchUpdate(
                @Path("spreadsheetId") String spreadsheetId,
                @Body BatchUpdateRequest body
        );
    }
    
    public static SheetsApi getInstance(Context context, GoogleSignInAccount account) {
        if (instance == null) {
            OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
            
            // Add authorization interceptor
            httpClient.addInterceptor(new Interceptor() {
                @Override
                public Response intercept(Chain chain) throws IOException {
                    Request original = chain.request();
                    
                    Request.Builder requestBuilder = original.newBuilder()
                            .header("Authorization", "Bearer " + account.getIdToken())
                            .header("Content-Type", "application/json");
                    
                    Request request = requestBuilder.build();
                    return chain.proceed(request);
                }
            });
            
            Gson gson = new GsonBuilder()
                    .setDateFormat("yyyy-MM-dd'T'HH:mm:ss")
                    .create();
            
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .client(httpClient.build())
                    .build();
            
            instance = retrofit.create(SheetsApi.class);
        }
        return instance;
    }
    
    // Response classes
    public static class SheetValuesResponse {
        private String range;
        private String majorDimension;
        private List<List<String>> values;
        
        public String getRange() { return range; }
        public String getMajorDimension() { return majorDimension; }
        public List<List<String>> getValues() { return values; }
    }
    
    public static class ValueRange {
        private String range;
        private String majorDimension;
        private List<List<String>> values;
        
        public ValueRange(String range, String majorDimension, List<List<String>> values) {
            this.range = range;
            this.majorDimension = majorDimension;
            this.values = values;
        }
    }
    
    public static class UpdateValuesResponse {
        private String spreadsheetId;
        private String updatedRange;
        private int updatedRows;
        private int updatedColumns;
        private int updatedCells;
        
        public String getSpreadsheetId() { return spreadsheetId; }
        public String getUpdatedRange() { return updatedRange; }
        public int getUpdatedRows() { return updatedRows; }
        public int getUpdatedColumns() { return updatedColumns; }
        public int getUpdatedCells() { return updatedCells; }
    }
    
    public static class BatchUpdateRequest {
        private List<ValueRange> data;
        private String valueInputOption = "USER_ENTERED";
        
        public BatchUpdateRequest(List<ValueRange> data) {
            this.data = data;
        }
    }
    
    public static class BatchUpdateResponse {
        private String spreadsheetId;
        private int totalUpdatedRows;
        private int totalUpdatedColumns;
        private int totalUpdatedCells;
        
        public String getSpreadsheetId() { return spreadsheetId; }
        public int getTotalUpdatedRows() { return totalUpdatedRows; }
        public int getTotalUpdatedColumns() { return totalUpdatedColumns; }
        public int getTotalUpdatedCells() { return totalUpdatedCells; }
    }
    
    // Utility method to read students from sheet
    public static void readStudentsFromSheet(Context context, GoogleSignInAccount account, 
                                           String spreadsheetId, String range,
                                           OnDataLoadedListener listener) {
        SheetsApi api = getInstance(context, account);
        
        Call<SheetValuesResponse> call = api.getValues(spreadsheetId, range, "ROWS");
        call.enqueue(new retrofit2.Callback<SheetValuesResponse>() {
            @Override
            public void onResponse(Call<SheetValuesResponse> call, 
                                 retrofit2.Response<SheetValuesResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listener.onDataLoaded(response.body().getValues());
                } else {
                    listener.onError("Failed to load data: " + response.message());
                }
            }
            
            @Override
            public void onFailure(Call<SheetValuesResponse> call, Throwable t) {
                listener.onError("Network error: " + t.getMessage());
            }
        });
    }
    
    public interface OnDataLoadedListener {
        void onDataLoaded(List<List<String>> values);
        void onError(String error);
    }
}
