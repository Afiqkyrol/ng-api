package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtGameSlotDto;
import com.cerouno.mythrift.games.ng.entity.DtGameSlot;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtGameSlotMapper {

    public static DtGameSlotDto toDto(DtGameSlot entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtGameSlotDto dto = new DtGameSlotDto();
        dto.setId(entity.getId());
        dto.setSlotKey(entity.getSlotKey());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setGameDay(entity.getGameDay());
        dto.setLocationName(entity.getLocationName());
        dto.setSnapshot(entity.getSnapshot());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtGameSlotDto> toDto(List<DtGameSlot> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtGameSlotDto> dtoList = new ArrayList<>();

        for (DtGameSlot entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
