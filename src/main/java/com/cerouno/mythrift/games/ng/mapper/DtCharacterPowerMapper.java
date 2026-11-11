package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtCharacterPowerDto;
import com.cerouno.mythrift.games.ng.entity.DtCharacterPower;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtCharacterPowerMapper {

    public static DtCharacterPowerDto toDto(DtCharacterPower entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtCharacterPowerDto dto = new DtCharacterPowerDto();
        dto.setId(entity.getId());
        dto.setLearnedFrom(entity.getLearnedFrom());
        dto.setLearnedTurn(entity.getLearnedTurn());
        dto.setCooldownLeft(entity.getCooldownLeft());
        dto.setUsesToday(entity.getUsesToday());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCharacter(DtCharacterMapper.toDto(entity.getCharacter(), false));
            dto.setPower(DtPowerMapper.toDto(entity.getPower(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtCharacterPowerDto> toDto(List<DtCharacterPower> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtCharacterPowerDto> dtoList = new ArrayList<>();

        for (DtCharacterPower entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
