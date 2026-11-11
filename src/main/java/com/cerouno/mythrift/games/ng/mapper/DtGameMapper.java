package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtGameDto;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtGameMapper {

    public static DtGameDto toDto(DtGame entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtGameDto dto = new DtGameDto();
        dto.setId(entity.getId());
        dto.setGameDay(entity.getGameDay());
        dto.setGameMinute(entity.getGameMinute());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setIsGameOver(entity.getIsGameOver());
        dto.setFame(entity.getFame());
        dto.setGuildRank(entity.getGuildRank());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setAvatar(DtCharacterMapper.toDto(entity.getAvatar(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtGameDto> toDto(List<DtGame> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtGameDto> dtoList = new ArrayList<>();

        for (DtGame entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
