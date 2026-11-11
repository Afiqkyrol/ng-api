package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStatLogDto;
import com.cerouno.mythrift.games.ng.entity.DtStatLog;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStatLogMapper {

    public static DtStatLogDto toDto(DtStatLog entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtStatLogDto dto = new DtStatLogDto();
        dto.setId(entity.getId());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setFieldName(entity.getFieldName());
        dto.setDelta(entity.getDelta());
        dto.setReason(entity.getReason());
        dto.setGameDay(entity.getGameDay());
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

    public static List<DtStatLogDto> toDto(List<DtStatLog> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStatLogDto> dtoList = new ArrayList<>();

        for (DtStatLog entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
