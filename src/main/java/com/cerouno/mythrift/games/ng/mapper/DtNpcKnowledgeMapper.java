package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtNpcKnowledgeDto;
import com.cerouno.mythrift.games.ng.entity.DtNpcKnowledge;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtNpcKnowledgeMapper {

    public static DtNpcKnowledgeDto toDto(DtNpcKnowledge entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtNpcKnowledgeDto dto = new DtNpcKnowledgeDto();
        dto.setId(entity.getId());
        dto.setLearnedTurn(entity.getLearnedTurn());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setNpc(DtCharacterMapper.toDto(entity.getNpc(), false));
            dto.setFact(DtStoryFactMapper.toDto(entity.getFact(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtNpcKnowledgeDto> toDto(List<DtNpcKnowledge> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtNpcKnowledgeDto> dtoList = new ArrayList<>();

        for (DtNpcKnowledge entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
