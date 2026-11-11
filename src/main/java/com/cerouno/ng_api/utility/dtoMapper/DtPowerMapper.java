package com.cerouno.ng_api.utility.dtoMapper;

import com.cerouno.ng_api.dto.DtPowerDto;
import com.cerouno.ng_api.entity.DtPower;
import com.cerouno.ng_api.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtPowerMapper {

    public static DtPowerDto toDto(DtPower entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtPowerDto dto = new DtPowerDto();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
        dto.setType(entity.getType());
        dto.setElements(entity.getElements());
        dto.setDefinition(entity.getDefinition());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtPowerDto> toDto(List<DtPower> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtPowerDto> dtoList = new ArrayList<>();

        for (DtPower entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
