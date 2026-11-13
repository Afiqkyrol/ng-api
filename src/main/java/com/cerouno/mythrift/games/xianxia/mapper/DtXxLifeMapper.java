package com.cerouno.mythrift.games.xianxia.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import com.cerouno.mythrift.games.xianxia.dto.DtXxLifeDto;
import com.cerouno.mythrift.games.xianxia.entity.DtXxLife;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtXxLifeMapper {

    public static DtXxLifeDto toDto(DtXxLife entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtXxLifeDto dto = new DtXxLifeDto();
        dto.setId(entity.getId());
        dto.setNumber(entity.getNumber());
        dto.setStatus(entity.getStatus());
        dto.setBornDay(entity.getBornDay());
        dto.setDiedDay(entity.getDiedDay());
        dto.setCause(entity.getCause());
        dto.setCharacterJson(entity.getCharacterJson());
        dto.setMerit(entity.getMerit());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setWorld(DtXxWorldMapper.toDto(entity.getWorld(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtXxLifeDto> toDto(List<DtXxLife> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtXxLifeDto> dtoList = new ArrayList<>();

        for (DtXxLife entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
