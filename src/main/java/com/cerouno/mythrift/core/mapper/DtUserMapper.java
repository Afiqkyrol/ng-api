package com.cerouno.mythrift.core.mapper;

import com.cerouno.mythrift.core.dto.DtUserDto;
import com.cerouno.mythrift.core.entity.DtUser;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtUserMapper {

    public static DtUserDto toDto (DtUser entity, boolean init){

        if(entity == null){
            return null;
        }

        DtUserDto dto = new DtUserDto();
        dto.setId(entity.getId());
        dto.setUsername(entity.getUsername());
        dto.setEmail(entity.getEmail());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            if (entity.getRole() != null) {
                dto.setRole(LtRoleMapper.toDto(entity.getRole(), false));
            }
            if (entity.getStatus() != null) {
                dto.setStatus(LtGeneralStatusMapper.toDto(entity.getStatus(), false));
            }
            if (entity.getCreatedBy() != null) {
                dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            }
            if (entity.getMaintainBy() != null) {
                dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
            }
        }

        return dto;
    }

    public static List<DtUserDto> toDto(List<DtUser> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtUserDto> dtoList = new ArrayList<>();

        for (DtUser entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
