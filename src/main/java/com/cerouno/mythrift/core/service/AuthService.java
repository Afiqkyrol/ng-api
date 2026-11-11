package com.cerouno.mythrift.core.service;

import com.cerouno.mythrift.core.dto.custom.ChangePasswordDto;
import com.cerouno.mythrift.core.dto.custom.LoginDto;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.core.dto.custom.ResetPasswordDto;
import com.cerouno.mythrift.core.entity.DtUser;

public interface AuthService {

    String login (RequestDto<LoginDto> request);

    String register (RequestDto<DtUser> request);

    void resetPassword(RequestDto<ResetPasswordDto> request);

    void changePassword(Long userId, RequestDto<ChangePasswordDto> request);
}
