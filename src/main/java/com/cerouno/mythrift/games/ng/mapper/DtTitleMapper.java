package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtTitleDto;
import com.cerouno.mythrift.games.ng.entity.DtTitle;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtTitleMapper {

    public static DtTitleDto toDto(DtTitle entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtTitleDto dto = new DtTitleDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setSaidBy(entity.getSaidBy());
        dto.setPlaceName(entity.getPlaceName());
        dto.setGameDay(entity.getGameDay());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setFearsome(entity.getFearsome());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtTitleDto> toDto(List<DtTitle> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtTitleDto> dtoList = new ArrayList<>();

        for (DtTitle entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
