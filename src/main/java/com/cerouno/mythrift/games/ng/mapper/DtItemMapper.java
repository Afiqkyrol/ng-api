package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtItemDto;
import com.cerouno.mythrift.games.ng.entity.DtItem;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtItemMapper {

    public static DtItemDto toDto(DtItem entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtItemDto dto = new DtItemDto();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
        dto.setType(entity.getType());
        dto.setRarity(entity.getRarity());
        dto.setPriceCp(entity.getPriceCp());
        dto.setDefinition(entity.getDefinition());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtItemDto> toDto(List<DtItem> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtItemDto> dtoList = new ArrayList<>();

        for (DtItem entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
