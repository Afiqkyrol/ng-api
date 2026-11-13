package com.cerouno.mythrift.games.xianxia.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import com.cerouno.mythrift.games.xianxia.dto.DtXxSceneDto;
import com.cerouno.mythrift.games.xianxia.entity.DtXxScene;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtXxSceneMapper {

    public static DtXxSceneDto toDto(DtXxScene entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtXxSceneDto dto = new DtXxSceneDto();
        dto.setId(entity.getId());
        dto.setDay(entity.getDay());
        dto.setKind(entity.getKind());
        dto.setResultJson(entity.getResultJson());
        dto.setText(entity.getText());
        dto.setNarration(entity.getNarration());
        dto.setNarrated(entity.getNarrated());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setLife(DtXxLifeMapper.toDto(entity.getLife(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtXxSceneDto> toDto(List<DtXxScene> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtXxSceneDto> dtoList = new ArrayList<>();

        for (DtXxScene entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
