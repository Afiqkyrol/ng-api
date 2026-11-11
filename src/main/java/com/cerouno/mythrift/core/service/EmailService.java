package com.cerouno.mythrift.core.service;

public interface EmailService {
    void sendPasswordResetEmail(String toEmail, String newPassword);

}
