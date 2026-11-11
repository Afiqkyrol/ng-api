package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStoryEntryDto;
import com.cerouno.mythrift.games.ng.entity.DtStoryEntry;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryEntryMapper {

    public static DtStoryEntryDto toDto(DtStoryEntry entity, boolean init) {
        if (entity == null) {
            return null;
        }

        DtStoryEntryDto dto = new DtStoryEntryDto();
        dto.setId(entity.getId());
        dto.setKind(entity.getKind());
        dto.setName(entity.getName());
        dto.setBody(entity.getBody());
        dto.setKnown(entity.getKnown());
        dto.setStatus(entity.getStatus());
        dto.setUpdatedSeq(entity.getUpdatedSeq());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setStory(DtStoryMapper.toDto(entity.getStory(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryEntryDto> toDto(List<DtStoryEntry> entityList, boolean init) {
        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryEntryDto> dtoList = new ArrayList<>();
        for (DtStoryEntry entity : entityList) {
            dtoList.add(toDto(entity, init));
        }
        return dtoList;
    }
}
