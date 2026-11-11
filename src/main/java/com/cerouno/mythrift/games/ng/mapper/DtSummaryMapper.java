package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtSummaryDto;
import com.cerouno.mythrift.games.ng.entity.DtSummary;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtSummaryMapper {

    public static DtSummaryDto toDto(DtSummary entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtSummaryDto dto = new DtSummaryDto();
        dto.setId(entity.getId());
        dto.setUpToTurn(entity.getUpToTurn());
        dto.setSummary(entity.getSummary());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtSummaryDto> toDto(List<DtSummary> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtSummaryDto> dtoList = new ArrayList<>();

        for (DtSummary entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
