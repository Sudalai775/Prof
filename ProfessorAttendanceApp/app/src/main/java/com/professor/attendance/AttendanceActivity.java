package com.professor.attendance;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.professor.attendance.model.Student;
import com.professor.attendance.utils.SheetsHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceActivity extends AppCompatActivity implements StudentAdapter.OnAttendanceClickListener {
    
    private AttendanceViewModel viewModel;
    private StudentAdapter adapter;
    private List<Student> studentList = new ArrayList<>();
    private SheetsHelper sheetsHelper;
    
    // Spreadsheet ID from: https://docs.google.com/spreadsheets/d/{SPREADSHEET_ID}/edit
    private static final String SPREADSHEET_ID = "1rGMSDmseYIanTYam3VNfpJlio4OAB9Yw5MkqsgUxP80";
    private static final String SHEET_NAME = "Attendance";
    
    private Toolbar toolbar;
    private RecyclerView recyclerViewStudents;
    private ProgressBar progressBar;
    private TextView tvClassInfo, tvDate, tvPresentCount, tvAbsentCount;
    private Button btnSubmit;
    
    private String className;
    private int presentCount = 0;
    private int absentCount = 0;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            Log.d("AttendanceActivity", "onCreate() called");
            setContentView(R.layout.activity_attendance);
            
            initializeViews();
            setupToolbar();
            getIntentData();
            setupRecyclerView();
            setupViewModel();
            setupSheetsHelper();
            loadStudents();
            
            // Set current date
            String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            tvDate.setText(currentDate);
            Log.d("AttendanceActivity", "onCreate() completed successfully");
        } catch (Exception e) {
            Log.e("AttendanceActivity", "Error in onCreate: " + e.getMessage(), e);
            Toast.makeText(this, "Error initializing: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        recyclerViewStudents = findViewById(R.id.recyclerViewStudents);
        progressBar = findViewById(R.id.progressBar);
        tvClassInfo = findViewById(R.id.tvClassInfo);
        tvDate = findViewById(R.id.tvDate);
        tvPresentCount = findViewById(R.id.tvPresentCount);
        tvAbsentCount = findViewById(R.id.tvAbsentCount);
        btnSubmit = findViewById(R.id.btnSubmit);
        
        btnSubmit.setOnClickListener(v -> submitAttendance());
    }
    
    private void setupToolbar() {
        try {
            setSupportActionBar(toolbar);
        } catch (IllegalStateException e) {
            // Theme already provides an action bar (window decor). Skip setting the toolbar.
        }
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
    
    private void getIntentData() {
        className = getIntent().getStringExtra("CLASS_NAME");
        if (className != null) {
            tvClassInfo.setText("Class: " + className);
        }
    }
    
    private void setupRecyclerView() {
        adapter = new StudentAdapter(studentList, this);
        recyclerViewStudents.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewStudents.setAdapter(adapter);
    }
    
    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(AttendanceViewModel.class);
        
        viewModel.getStudents().observe(this, students -> {
            studentList.clear();
            studentList.addAll(students);
            adapter.notifyDataSetChanged();
            progressBar.setVisibility(View.GONE);
            updateAttendanceCounts();
        });
        
        viewModel.getErrorMessage().observe(this, error -> {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Error: " + error, Toast.LENGTH_LONG).show();
        });
    }
    
    private void setupSheetsHelper() {
        try {
            Log.d("AttendanceActivity", "Setting up SheetsHelper with spreadsheet ID: " + SPREADSHEET_ID);
            sheetsHelper = new SheetsHelper(this, SPREADSHEET_ID);
            Log.d("AttendanceActivity", "SheetsHelper initialized");
        } catch (Exception e) {
            Log.e("AttendanceActivity", "Error initializing SheetsHelper: " + e.getMessage(), e);
            Toast.makeText(this, "Sheets not configured", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void loadStudents() {
        progressBar.setVisibility(View.VISIBLE);
        Log.d("AttendanceActivity", "loadStudents() called");
        
        if (sheetsHelper != null) {
            Log.d("AttendanceActivity", "Getting access token from SheetsHelper...");
            // Try to load from Sheets (getAccessToken runs callbacks on a background thread)
            sheetsHelper.getAccessToken((token, error) -> {
                Log.d("AttendanceActivity", "TokenCallback: token=" + (token != null ? "OK" : "null") + ", error=" + error);
                String tokenStatus = token != null ? "Token OK: " + token.substring(0, Math.min(20, token.length())) + "..." : "Token failed: " + error;
                runOnUiThread(() -> Toast.makeText(AttendanceActivity.this, "SheetsHelper: " + tokenStatus, Toast.LENGTH_LONG).show());
                
                if (token != null) {
                    try {
                        List<List<Object>> rows = sheetsHelper.getRows(token, SHEET_NAME + "!A2:D100");
                        Log.d("AttendanceActivity", "Fetched " + rows.size() + " rows from Sheets");
                        runOnUiThread(() -> Toast.makeText(AttendanceActivity.this, "Sheets API: Fetched " + rows.size() + " rows", Toast.LENGTH_LONG).show());
                        List<Student> students = new ArrayList<>();
                        for (List<Object> row : rows) {
                            if (row.size() >= 3) {
                                String id = row.get(0).toString();
                                String name = row.get(1).toString();
                                String email = row.get(2).toString();
                                Student student = new Student(id, name, email);
                                student.setStatus("P"); // Default present
                                students.add(student);
                            }
                        }
                        // Post UI updates to the main thread
                        runOnUiThread(() -> {
                            if (students.isEmpty()) {
                                Log.w("AttendanceActivity", "No students returned from Sheets, using fallback data");
                                loadLocalStudents();
                            } else {
                                viewModel.setStudents(students);
                            }
                        });
                    } catch (Exception e) {
                        Log.e("AttendanceActivity", "Error loading from Sheets: " + e.getMessage());
                        runOnUiThread(() -> {
                            Toast.makeText(AttendanceActivity.this, "Sheets API Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            loadLocalStudents();
                        }); // Fallback to local data on main thread
                    }
                } else {
                    Log.w("AttendanceActivity", "Failed to get access token: " + error);
                    runOnUiThread(this::loadLocalStudents); // Fallback if OAuth fails
                }
            });
        } else {
            loadLocalStudents();
        }
    }
    
    private void loadLocalStudents() {
        // Fallback: use hardcoded data (for testing without Sheets)
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            List<Student> students = new ArrayList<>();
            for (int i = 1; i <= 30; i++) {
                Student student = new Student(
                        "S202300" + i,
                        "Student " + i,
                        "student" + i + "@university.edu"
                );
                student.setStatus("P");
                students.add(student);
            }
            viewModel.setStudents(students);
        }, 2000);
    }
    
    @Override
    public void onAttendanceClick(int position, String status) {
        Student student = studentList.get(position);
        student.setStatus(status);
        adapter.notifyItemChanged(position);
        updateAttendanceCounts();
    }
    
    private void updateAttendanceCounts() {
        presentCount = 0;
        absentCount = 0;
        
        for (Student student : studentList) {
            if ("P".equals(student.getStatus())) {
                presentCount++;
            } else if ("A".equals(student.getStatus())) {
                absentCount++;
            }
        }
        
        tvPresentCount.setText("Present: " + presentCount);
        tvAbsentCount.setText("Absent: " + absentCount);
    }
    
    private void submitAttendance() {
        if (studentList.isEmpty()) {
            Toast.makeText(this, "No students to submit", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Check if all students are marked
        for (Student student : studentList) {
            if (student.getStatus() == null || student.getStatus().isEmpty()) {
                Toast.makeText(this, "Please mark attendance for all students", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        
        // Start Signature Activity
        Intent intent = new Intent(this, SignatureActivity.class);
        intent.putExtra("CLASS_NAME", className);
        intent.putExtra("PRESENT_COUNT", presentCount);
        intent.putExtra("ABSENT_COUNT", absentCount);
        
        // Pass student data (simplified - in real app, use ViewModel or database)
        ArrayList<String> studentData = new ArrayList<>();
        for (Student student : studentList) {
            studentData.add(student.getId() + ":" + student.getName() + ":" + student.getStatus());
        }
        intent.putStringArrayListExtra("STUDENT_DATA", studentData);
        
        startActivity(intent);
    }
}
