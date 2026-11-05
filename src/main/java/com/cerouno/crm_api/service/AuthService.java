package com.cerouno.crm_api.service;

import com.cerouno.crm_api.dto.custom.ChangePasswordDto;
import com.cerouno.crm_api.dto.custom.LoginDto;
import com.cerouno.crm_api.dto.custom.RequestDto;
import com.cerouno.crm_api.dto.custom.ResetPasswordDto;
import com.cerouno.crm_api.entity.DtUser;

public interface AuthService {

    String login (RequestDto<LoginDto> request);

    String register (RequestDto<DtUser> request);

    void resetPassword(RequestDto<ResetPasswordDto> request);

    void changePassword(Long userId, RequestDto<ChangePasswordDto> request);
}
