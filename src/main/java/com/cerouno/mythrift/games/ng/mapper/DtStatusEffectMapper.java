package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStatusEffectDto;
import com.cerouno.mythrift.games.ng.entity.DtStatusEffect;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStatusEffectMapper {

    public static DtStatusEffectDto toDto(DtStatusEffect entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtStatusEffectDto dto = new DtStatusEffectDto();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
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

    public static List<DtStatusEffectDto> toDto(List<DtStatusEffect> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStatusEffectDto> dtoList = new ArrayList<>();

        for (DtStatusEffect entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
