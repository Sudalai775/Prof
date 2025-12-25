package com.professor.attendance;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    
    private static final int RC_SIGN_IN = 100;
    private static final String[] SCOPES = {
            "https://www.googleapis.com/auth/spreadsheets",
            "https://www.googleapis.com/auth/drive.file"
    };
    
    private GoogleSignInClient googleSignInClient;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private View layoutClassSelection;
    private Spinner spinnerClasses;
    private Button btnLoadAttendance;
    private TextView tvError;
    
    private List<String> classList = new ArrayList<>();
    private String selectedClass;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d("MainActivity", "onCreate() called");
        setContentView(R.layout.activity_main);
        
        initializeViews();
        setupGoogleSignIn();
        setupListeners();
        
        // Check if already signed in
        checkExistingSignIn();
    }
    
    private void initializeViews() {
        tvStatus = findViewById(R.id.tvStatus);
        progressBar = findViewById(R.id.progressBar);
        layoutClassSelection = findViewById(R.id.layoutClassSelection);
        spinnerClasses = findViewById(R.id.spinnerClasses);
        btnLoadAttendance = findViewById(R.id.btnLoadAttendance);
        tvError = findViewById(R.id.tvError);
        
        // Configure Google Sign-In Button
        com.google.android.gms.common.SignInButton signInButton = findViewById(R.id.btnGoogleSignIn);
        signInButton.setSize(com.google.android.gms.common.SignInButton.SIZE_WIDE);
    }
    
    private void setupGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(new com.google.android.gms.common.api.Scope(SCOPES[0]),
                        new com.google.android.gms.common.api.Scope(SCOPES[1]))
                .build();
        
        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }
    
    private void setupListeners() {
        findViewById(R.id.btnGoogleSignIn).setOnClickListener(v -> signIn());
        
        spinnerClasses.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    selectedClass = classList.get(position);
                    btnLoadAttendance.setVisibility(View.VISIBLE);
                } else {
                    btnLoadAttendance.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                btnLoadAttendance.setVisibility(View.GONE);
            }
        });
        
        btnLoadAttendance.setOnClickListener(v -> loadAttendanceSheet());
    }
    
    private void checkExistingSignIn() {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(this);
        if (account != null) {
            updateUI(account);
            loadClassesFromSheet();
        } else {
            tvStatus.setText("Not signed in");
        }
    }
    
    private void signIn() {
        progressBar.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        
        Intent signInIntent = googleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            handleSignInResult(task);
        }
    }
    
    private void handleSignInResult(Task<GoogleSignInAccount> task) {
        progressBar.setVisibility(View.GONE);
        
        try {
            GoogleSignInAccount account = task.getResult(ApiException.class);
            updateUI(account);
            loadClassesFromSheet();
        } catch (ApiException e) {
            tvError.setText("Sign-in failed: " + e.getMessage());
            tvError.setVisibility(View.VISIBLE);
            tvStatus.setText("Sign-in failed");
        }
    }
    
    private void updateUI(GoogleSignInAccount account) {
        if (account != null) {
            String welcome = "Welcome, " + account.getDisplayName() + "!";
            tvStatus.setText(welcome);
            layoutClassSelection.setVisibility(View.VISIBLE);
            findViewById(R.id.btnGoogleSignIn).setVisibility(View.GONE);
        }
    }
    
    private void loadClassesFromSheet() {
        progressBar.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        
        Log.d("MainActivity", "loadClassesFromSheet() called");
        
        // Simulate loading classes (replace with actual API call)
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                classList.clear();
                classList.add("Select Class/Section");
                classList.add("CS101 - Section A");
                classList.add("CS102 - Section B");
                classList.add("MATH201 - Section C");
                
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        MainActivity.this,
                        android.R.layout.simple_spinner_item,
                        classList
                );
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerClasses.setAdapter(adapter);
                
                progressBar.setVisibility(View.GONE);
                Log.d("MainActivity", "Classes loaded successfully");
            } catch (Exception e) {
                Log.e("MainActivity", "Error loading classes: " + e.getMessage(), e);
                Toast.makeText(MainActivity.this, "Error loading classes: " + e.getMessage(), Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
            }
        }, 1500);
    }
    
    private void loadAttendanceSheet() {
        try {
            Log.d("MainActivity", "loadAttendanceSheet() called with class: " + selectedClass);
            if (selectedClass == null || selectedClass.isEmpty()) {
                Toast.makeText(this, "Please select a class", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Start Attendance Activity
            Intent intent = new Intent(MainActivity.this, AttendanceActivity.class);
            intent.putExtra("CLASS_NAME", selectedClass);
            startActivity(intent);
            Log.d("MainActivity", "AttendanceActivity started successfully");
        } catch (Exception e) {
            Log.e("MainActivity", "Error loading attendance sheet: " + e.getMessage(), e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    public void signOut(View view) {
        googleSignInClient.signOut().addOnCompleteListener(this, task -> {
            tvStatus.setText("Signed out");
            layoutClassSelection.setVisibility(View.GONE);
            findViewById(R.id.btnGoogleSignIn).setVisibility(View.VISIBLE);
            classList.clear();
            spinnerClasses.setAdapter(null);
        });
    }
}
