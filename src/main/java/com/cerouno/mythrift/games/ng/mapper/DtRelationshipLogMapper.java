package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtRelationshipLogDto;
import com.cerouno.mythrift.games.ng.entity.DtRelationshipLog;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtRelationshipLogMapper {

    public static DtRelationshipLogDto toDto(DtRelationshipLog entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtRelationshipLogDto dto = new DtRelationshipLogDto();
        dto.setId(entity.getId());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setMeter(entity.getMeter());
        dto.setDelta(entity.getDelta());
        dto.setReason(entity.getReason());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setSubject(DtCharacterMapper.toDto(entity.getSubject(), false));
            dto.setTarget(DtCharacterMapper.toDto(entity.getTarget(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtRelationshipLogDto> toDto(List<DtRelationshipLog> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtRelationshipLogDto> dtoList = new ArrayList<>();

        for (DtRelationshipLog entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
