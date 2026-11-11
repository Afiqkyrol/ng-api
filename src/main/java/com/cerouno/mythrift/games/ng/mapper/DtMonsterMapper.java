package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtMonsterDto;
import com.cerouno.mythrift.games.ng.entity.DtMonster;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtMonsterMapper {

    public static DtMonsterDto toDto(DtMonster entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtMonsterDto dto = new DtMonsterDto();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
        dto.setLevel(entity.getLevel());
        dto.setRankCode(entity.getRankCode());
        dto.setXp(entity.getXp());
        dto.setDefinition(entity.getDefinition());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        dto.setLevelMin(entity.getLevelMin());
        dto.setLevelMax(entity.getLevelMax());
        return dto;
    }

    public static List<DtMonsterDto> toDto(List<DtMonster> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtMonsterDto> dtoList = new ArrayList<>();

        for (DtMonster entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
