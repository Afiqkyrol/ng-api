package com.cerouno.mythrift.core.mapper;

import com.cerouno.mythrift.core.dto.LtRoleDto;
import com.cerouno.mythrift.core.entity.LtRole;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LtRoleMapper {

    public static LtRoleDto toDto(LtRole entity, boolean init) {

        if (entity == null) {
            return null;
        }

        LtRoleDto dto = new LtRoleDto();
        dto.setId(entity.getId());
        dto.setRole(entity.getRole());
        dto.setDescription(entity.getDescription());
        dto.setStatus(entity.getStatus());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            if (entity.getCreatedBy() != null) {
                dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            }
            if (entity.getMaintainBy() != null) {
                dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
            }
        }

        return dto;
    }

    public static List<LtRoleDto> toDto(List<LtRole> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<LtRoleDto> dtoList = new ArrayList<>();

        for (LtRole entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
