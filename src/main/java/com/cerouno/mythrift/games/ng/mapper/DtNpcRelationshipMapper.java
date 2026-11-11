package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtNpcRelationshipDto;
import com.cerouno.mythrift.games.ng.entity.DtNpcRelationship;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtNpcRelationshipMapper {

    public static DtNpcRelationshipDto toDto(DtNpcRelationship entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtNpcRelationshipDto dto = new DtNpcRelationshipDto();
        dto.setId(entity.getId());
        dto.setFriendship(entity.getFriendship());
        dto.setAffection(entity.getAffection());
        dto.setLabel(entity.getLabel());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setNpcA(DtCharacterMapper.toDto(entity.getNpcA(), false));
            dto.setNpcB(DtCharacterMapper.toDto(entity.getNpcB(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtNpcRelationshipDto> toDto(List<DtNpcRelationship> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtNpcRelationshipDto> dtoList = new ArrayList<>();

        for (DtNpcRelationship entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
