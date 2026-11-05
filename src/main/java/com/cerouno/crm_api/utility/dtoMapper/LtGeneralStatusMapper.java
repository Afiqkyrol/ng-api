package com.cerouno.crm_api.utility.dtoMapper;

import com.cerouno.crm_api.dto.LtGeneralStatusDto;
import com.cerouno.crm_api.entity.LtGeneralStatus;
import com.cerouno.crm_api.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LtGeneralStatusMapper {

    public static LtGeneralStatusDto toDto(LtGeneralStatus entity, boolean init) {

        if (entity == null) {
            return null;
        }

        LtGeneralStatusDto dto = new LtGeneralStatusDto();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setDescription(entity.getDescription());
        dto.setActive(entity.getActive());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            if(entity.getCreatedBy() != null){
                dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            }
            if(entity.getMaintainBy() != null){
                dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
            }
        }

        return dto;
    }

    public static List<LtGeneralStatusDto> toDto(List<LtGeneralStatus> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<LtGeneralStatusDto> dtoList = new ArrayList<>();

        for (LtGeneralStatus entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
