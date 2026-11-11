package com.cerouno.ng_api.utility.dtoMapper;

import com.cerouno.ng_api.dto.DtFactionDto;
import com.cerouno.ng_api.entity.DtFaction;
import com.cerouno.ng_api.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtFactionMapper {

    public static DtFactionDto toDto(DtFaction entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtFactionDto dto = new DtFactionDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setType(entity.getType());
        dto.setDescription(entity.getDescription());
        dto.setReputation(entity.getReputation());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtFactionDto> toDto(List<DtFaction> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtFactionDto> dtoList = new ArrayList<>();

        for (DtFaction entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
