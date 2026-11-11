package com.cerouno.ng_api.service;

public interface EmailService {
    void sendPasswordResetEmail(String toEmail, String newPassword);

}
