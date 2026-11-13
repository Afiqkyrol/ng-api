package com.cerouno.mythrift.games.xianxia.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import com.cerouno.mythrift.games.xianxia.dto.DtXxWorldDto;
import com.cerouno.mythrift.games.xianxia.entity.DtXxWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtXxWorldMapper {

    public static DtXxWorldDto toDto(DtXxWorld entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtXxWorldDto dto = new DtXxWorldDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setSeed(entity.getSeed());
        dto.setDay(entity.getDay());
        dto.setStateJson(entity.getStateJson());
        dto.setContentVer(entity.getContentVer());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setUser(DtUserMapper.toDto(entity.getUser(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtXxWorldDto> toDto(List<DtXxWorld> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtXxWorldDto> dtoList = new ArrayList<>();

        for (DtXxWorld entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
