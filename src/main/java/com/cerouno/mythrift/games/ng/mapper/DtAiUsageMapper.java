package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtAiUsageDto;
import com.cerouno.mythrift.games.ng.entity.DtAiUsage;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtAiUsageMapper {

    public static DtAiUsageDto toDto(DtAiUsage entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtAiUsageDto dto = new DtAiUsageDto();
        dto.setId(entity.getId());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setRole(entity.getRole());
        dto.setModel(entity.getModel());
        dto.setInputTokens(entity.getInputTokens());
        dto.setOutputTokens(entity.getOutputTokens());
        dto.setCacheReadTokens(entity.getCacheReadTokens());
        dto.setCacheWriteTokens(entity.getCacheWriteTokens());
        dto.setDurationMs(entity.getDurationMs());
        dto.setRequestMs(entity.getRequestMs());
        dto.setCostMicroUsd(entity.getCostMicroUsd());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtAiUsageDto> toDto(List<DtAiUsage> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtAiUsageDto> dtoList = new ArrayList<>();

        for (DtAiUsage entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
