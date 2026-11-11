package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStoryThreadDto;
import com.cerouno.mythrift.games.ng.entity.DtStoryThread;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryThreadMapper {

    public static DtStoryThreadDto toDto(DtStoryThread entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtStoryThreadDto dto = new DtStoryThreadDto();
        dto.setId(entity.getId());
        dto.setTitle(entity.getTitle());
        dto.setPlan(entity.getPlan());
        dto.setStatus(entity.getStatus());
        dto.setStartedTurn(entity.getStartedTurn());
        dto.setUpdatedTurn(entity.getUpdatedTurn());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryThreadDto> toDto(List<DtStoryThread> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryThreadDto> dtoList = new ArrayList<>();

        for (DtStoryThread entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
