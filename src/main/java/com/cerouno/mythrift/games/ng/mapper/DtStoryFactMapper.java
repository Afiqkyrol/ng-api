package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStoryFactDto;
import com.cerouno.mythrift.games.ng.entity.DtStoryFact;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryFactMapper {

    public static DtStoryFactDto toDto(DtStoryFact entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtStoryFactDto dto = new DtStoryFactDto();
        dto.setId(entity.getId());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setFact(entity.getFact());
        dto.setTags(entity.getTags());
        dto.setActive(entity.getActive());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryFactDto> toDto(List<DtStoryFact> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryFactDto> dtoList = new ArrayList<>();

        for (DtStoryFact entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
