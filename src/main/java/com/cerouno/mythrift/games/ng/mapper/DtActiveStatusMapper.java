package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtActiveStatusDto;
import com.cerouno.mythrift.games.ng.entity.DtActiveStatus;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtActiveStatusMapper {

    public static DtActiveStatusDto toDto(DtActiveStatus entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtActiveStatusDto dto = new DtActiveStatusDto();
        dto.setId(entity.getId());
        dto.setTurnsLeft(entity.getTurnsLeft());
        dto.setStacks(entity.getStacks());
        dto.setDamagePerTurn(entity.getDamagePerTurn());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCharacter(DtCharacterMapper.toDto(entity.getCharacter(), false));
            dto.setStatusEffect(DtStatusEffectMapper.toDto(entity.getStatusEffect(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtActiveStatusDto> toDto(List<DtActiveStatus> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtActiveStatusDto> dtoList = new ArrayList<>();

        for (DtActiveStatus entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
