package com.examsphere.service;

import com.examsphere.model.Student;
import com.examsphere.model.Admin;
import com.examsphere.exception.InvalidUserException;

public interface UserService {

    void registerStudent(Student student) throws InvalidUserException;

    void registerAdmin(Admin admin) throws InvalidUserException;

    void displayStudent(Student student);

    void displayAdmin(Admin admin);
}