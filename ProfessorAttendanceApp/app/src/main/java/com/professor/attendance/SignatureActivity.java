package com.professor.attendance;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

public class SignatureActivity extends AppCompatActivity {
    
    private SignatureView signatureView;
    private Button btnClear, btnSign;
    
    private String className;
    private int presentCount, absentCount;
    private ArrayList<String> studentData;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signature);
        
        initializeViews();
        getIntentData();
        setupListeners();
    }
    
    private void initializeViews() {
        signatureView = findViewById(R.id.signatureView);
        btnClear = findViewById(R.id.btnClear);
        btnSign = findViewById(R.id.btnSign);
    }
    
    private void getIntentData() {
        className = getIntent().getStringExtra("CLASS_NAME");
        presentCount = getIntent().getIntExtra("PRESENT_COUNT", 0);
        absentCount = getIntent().getIntExtra("ABSENT_COUNT", 0);
        studentData = getIntent().getStringArrayListExtra("STUDENT_DATA");
    }
    
    private void setupListeners() {
        btnClear.setOnClickListener(v -> signatureView.clear());
        
        btnSign.setOnClickListener(v -> {
            if (signatureView.isEmpty()) {
                Toast.makeText(this, "Please provide your signature", Toast.LENGTH_SHORT).show();
                return;
            }
            
            processSignatureAndSubmit();
        });
    }
    
    private void processSignatureAndSubmit() {
        // Get signature as bitmap
        Bitmap signatureBitmap = signatureView.getSignatureBitmap();
        
        if (signatureBitmap != null) {
            // Convert to base64
            String base64Signature = bitmapToBase64(signatureBitmap);
            
            // Submit attendance to Google Sheets
            submitAttendanceToSheets(base64Signature);
        } else {
            Toast.makeText(this, "Failed to capture signature", Toast.LENGTH_SHORT).show();
        }
    }
    
    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }
    
    private void submitAttendanceToSheets(String signatureBase64) {
        // Show loading
        btnSign.setEnabled(false);
        btnSign.setText("Submitting...");
        
        // Simulate API call to Google Sheets
        new android.os.Handler().postDelayed(() -> {
            // In real implementation, use SheetsApiService
            // to update Google Sheets with attendance data and signature
            
            Toast.makeText(this, 
                    "Attendance submitted successfully!\n" +
                    "Class: " + className + "\n" +
                    "Present: " + presentCount + " | Absent: " + absentCount, 
                    Toast.LENGTH_LONG).show();
            
            // Return to main activity
            finishAffinity();
            startActivity(new Intent(this, MainActivity.class));
        }, 3000);
    }
    
    @Override
    public void onBackPressed() {
        Toast.makeText(this, "Please sign to submit attendance", Toast.LENGTH_SHORT).show();
    }
}
