package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtFlagDto;
import com.cerouno.mythrift.games.ng.entity.DtFlag;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtFlagMapper {

    public static DtFlagDto toDto(DtFlag entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtFlagDto dto = new DtFlagDto();
        dto.setId(entity.getId());
        dto.setFlagKey(entity.getFlagKey());
        dto.setFlagValue(entity.getFlagValue());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtFlagDto> toDto(List<DtFlag> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtFlagDto> dtoList = new ArrayList<>();

        for (DtFlag entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
