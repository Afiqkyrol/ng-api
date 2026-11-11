package com.cerouno.mythrift.core.dto.custom;

public class ResetPasswordDto {

    private String email;

    public ResetPasswordDto() {
    }

    public ResetPasswordDto(String email) {
        this.email = email;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
