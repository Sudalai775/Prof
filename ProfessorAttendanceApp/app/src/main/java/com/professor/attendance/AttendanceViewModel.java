package com.professor.attendance;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.professor.attendance.model.Student;

import java.util.ArrayList;
import java.util.List;

public class AttendanceViewModel extends ViewModel {
    
    private MutableLiveData<List<Student>> students = new MutableLiveData<>();
    private MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private MutableLiveData<Boolean> isLoading = new MutableLiveData<>();
    
    public AttendanceViewModel() {
        isLoading.setValue(false);
    }
    
    public LiveData<List<Student>> getStudents() {
        return students;
    }
    
    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }
    
    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }
    
    public void setStudents(List<Student> studentList) {
        students.setValue(studentList);
    }
    
    public void setError(String error) {
        errorMessage.setValue(error);
    }
    
    public void setLoading(boolean loading) {
        isLoading.setValue(loading);
    }
    
    public void updateStudentStatus(int position, String status) {
        List<Student> currentList = students.getValue();
        if (currentList != null && position >= 0 && position < currentList.size()) {
            currentList.get(position).setStatus(status);
            students.setValue(currentList);
        }
    }
}
