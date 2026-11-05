package com.cerouno.crm_api.service;

public interface EmailService {
    void sendPasswordResetEmail(String toEmail, String newPassword);

}
