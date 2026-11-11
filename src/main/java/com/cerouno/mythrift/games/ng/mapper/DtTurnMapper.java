package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtTurnDto;
import com.cerouno.mythrift.games.ng.entity.DtTurn;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtTurnMapper {

    public static DtTurnDto toDto(DtTurn entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtTurnDto dto = new DtTurnDto();
        dto.setId(entity.getId());
        dto.setTurnNumber(entity.getTurnNumber());
        dto.setPlayerInput(entity.getPlayerInput());
        dto.setEngineResult(entity.getEngineResult());
        dto.setCalculation(entity.getCalculation());
        dto.setNarration(entity.getNarration());
        dto.setSuggestions(entity.getSuggestions());
        dto.setSceneEdits(entity.getSceneEdits());
        dto.setRejectedOptions(entity.getRejectedOptions());
        dto.setHighlights(entity.getHighlights());
        dto.setFightReport(entity.getFightReport());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtTurnDto> toDto(List<DtTurn> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtTurnDto> dtoList = new ArrayList<>();

        for (DtTurn entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
