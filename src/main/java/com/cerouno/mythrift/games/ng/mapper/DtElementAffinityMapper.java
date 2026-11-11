package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtElementAffinityDto;
import com.cerouno.mythrift.games.ng.entity.DtElementAffinity;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtElementAffinityMapper {

    public static DtElementAffinityDto toDto(DtElementAffinity entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtElementAffinityDto dto = new DtElementAffinityDto();
        dto.setId(entity.getId());
        dto.setElement(entity.getElement());
        dto.setAffinity(entity.getAffinity());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCharacter(DtCharacterMapper.toDto(entity.getCharacter(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtElementAffinityDto> toDto(List<DtElementAffinity> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtElementAffinityDto> dtoList = new ArrayList<>();

        for (DtElementAffinity entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
