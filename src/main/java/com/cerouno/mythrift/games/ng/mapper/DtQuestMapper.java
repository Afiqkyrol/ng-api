package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtQuestDto;
import com.cerouno.mythrift.games.ng.entity.DtQuest;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtQuestMapper {

    public static DtQuestDto toDto(DtQuest entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtQuestDto dto = new DtQuestDto();
        dto.setId(entity.getId());
        dto.setTitle(entity.getTitle());
        dto.setRankCode(entity.getRankCode());
        dto.setObjective(entity.getObjective());
        dto.setReward(entity.getReward());
        dto.setDeadlineDay(entity.getDeadlineDay());
        dto.setPostedDay(entity.getPostedDay());
        dto.setStatus(entity.getStatus());
        dto.setGuild(entity.getGuild());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setGiver(DtCharacterMapper.toDto(entity.getGiver(), false));
            dto.setLocation(DtLocationMapper.toDto(entity.getLocation(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtQuestDto> toDto(List<DtQuest> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtQuestDto> dtoList = new ArrayList<>();

        for (DtQuest entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
