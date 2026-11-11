package com.cerouno.ng_api.utility.dtoMapper;

import com.cerouno.ng_api.dto.DtLocationDto;
import com.cerouno.ng_api.entity.DtLocation;
import com.cerouno.ng_api.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtLocationMapper {

    public static DtLocationDto toDto(DtLocation entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtLocationDto dto = new DtLocationDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setType(entity.getType());
        dto.setLevelMin(entity.getLevelMin());
        dto.setLevelMax(entity.getLevelMax());
        dto.setDescription(entity.getDescription());
        dto.setHasTeleport(entity.getHasTeleport());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setParent(DtLocationMapper.toDto(entity.getParent(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtLocationDto> toDto(List<DtLocation> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtLocationDto> dtoList = new ArrayList<>();

        for (DtLocation entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
