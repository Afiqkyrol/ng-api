package com.cerouno.mythrift.games.xianxia.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import com.cerouno.mythrift.games.xianxia.dto.DtXxAiUsageDto;
import com.cerouno.mythrift.games.xianxia.entity.DtXxAiUsage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtXxAiUsageMapper {

    public static DtXxAiUsageDto toDto(DtXxAiUsage entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtXxAiUsageDto dto = new DtXxAiUsageDto();
        dto.setId(entity.getId());
        dto.setRole(entity.getRole());
        dto.setModel(entity.getModel());
        dto.setInputTokens(entity.getInputTokens());
        dto.setOutputTokens(entity.getOutputTokens());
        dto.setCacheReadTokens(entity.getCacheReadTokens());
        dto.setCacheWriteTokens(entity.getCacheWriteTokens());
        dto.setCostMicroUsd(entity.getCostMicroUsd());
        dto.setDurationMs(entity.getDurationMs());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setWorld(DtXxWorldMapper.toDto(entity.getWorld(), false));
            dto.setScene(DtXxSceneMapper.toDto(entity.getScene(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtXxAiUsageDto> toDto(List<DtXxAiUsage> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtXxAiUsageDto> dtoList = new ArrayList<>();

        for (DtXxAiUsage entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
