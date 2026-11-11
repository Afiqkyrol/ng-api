package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtRelationshipDto;
import com.cerouno.mythrift.games.ng.entity.DtRelationship;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtRelationshipMapper {

    public static DtRelationshipDto toDto(DtRelationship entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtRelationshipDto dto = new DtRelationshipDto();
        dto.setId(entity.getId());
        dto.setFriendship(entity.getFriendship());
        dto.setAffection(entity.getAffection());
        dto.setRomanceStatus(entity.getRomanceStatus());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setNpc(DtCharacterMapper.toDto(entity.getNpc(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtRelationshipDto> toDto(List<DtRelationship> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtRelationshipDto> dtoList = new ArrayList<>();

        for (DtRelationship entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
