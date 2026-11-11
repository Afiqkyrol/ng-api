package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStoryMessageDto;
import com.cerouno.mythrift.games.ng.entity.DtStoryMessage;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryMessageMapper {

    public static DtStoryMessageDto toDto(DtStoryMessage entity, boolean init) {
        if (entity == null) {
            return null;
        }

        DtStoryMessageDto dto = new DtStoryMessageDto();
        dto.setId(entity.getId());
        dto.setSeq(entity.getSeq());
        dto.setRole(entity.getRole());
        dto.setKind(entity.getKind());
        dto.setContent(entity.getContent());
        dto.setSuggestions(entity.getSuggestions());
        dto.setStateBefore(entity.getStateBefore());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setStory(DtStoryMapper.toDto(entity.getStory(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryMessageDto> toDto(List<DtStoryMessage> entityList, boolean init) {
        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryMessageDto> dtoList = new ArrayList<>();
        for (DtStoryMessage entity : entityList) {
            dtoList.add(toDto(entity, init));
        }
        return dtoList;
    }
}
