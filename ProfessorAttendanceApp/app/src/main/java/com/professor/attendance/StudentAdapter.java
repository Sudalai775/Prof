package com.professor.attendance;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.professor.attendance.model.Student;

import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {
    
    private List<Student> studentList;
    private OnAttendanceClickListener listener;
    
    public interface OnAttendanceClickListener {
        void onAttendanceClick(int position, String status);
    }
    
    public StudentAdapter(List<Student> studentList, OnAttendanceClickListener listener) {
        this.studentList = studentList;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student, parent, false);
        return new StudentViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        Student student = studentList.get(position);
        holder.bind(student, position);
    }
    
    @Override
    public int getItemCount() {
        return studentList.size();
    }
    
    public class StudentViewHolder extends RecyclerView.ViewHolder {
        
        private TextView tvStudentName, tvStudentId;
        private Button btnPresent, btnAbsent;
        
        public StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvStudentId = itemView.findViewById(R.id.tvStudentId);
            btnPresent = itemView.findViewById(R.id.btnPresent);
            btnAbsent = itemView.findViewById(R.id.btnAbsent);
        }
        
        public void bind(Student student, int position) {
            tvStudentName.setText(student.getName());
            tvStudentId.setText("ID: " + student.getId());
            
            // Update button states based on current status
            updateButtonStates(student.getStatus());
            
            btnPresent.setOnClickListener(v -> {
                student.setStatus("P");
                updateButtonStates("P");
                listener.onAttendanceClick(position, "P");
            });
            
            btnAbsent.setOnClickListener(v -> {
                student.setStatus("A");
                updateButtonStates("A");
                listener.onAttendanceClick(position, "A");
            });
        }
        
        private void updateButtonStates(String status) {
            if ("P".equals(status)) {
                btnPresent.setAlpha(1.0f);
                btnAbsent.setAlpha(0.5f);
                btnPresent.setEnabled(false);
                btnAbsent.setEnabled(true);
            } else if ("A".equals(status)) {
                btnPresent.setAlpha(0.5f);
                btnAbsent.setAlpha(1.0f);
                btnPresent.setEnabled(true);
                btnAbsent.setEnabled(false);
            } else {
                btnPresent.setAlpha(1.0f);
                btnAbsent.setAlpha(1.0f);
                btnPresent.setEnabled(true);
                btnAbsent.setEnabled(true);
            }
        }
    }
}
