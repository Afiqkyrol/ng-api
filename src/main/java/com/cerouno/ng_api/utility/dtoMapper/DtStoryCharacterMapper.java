package com.cerouno.ng_api.utility.dtoMapper;

import com.cerouno.ng_api.dto.DtStoryCharacterDto;
import com.cerouno.ng_api.entity.DtStoryCharacter;
import com.cerouno.ng_api.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryCharacterMapper {

    public static DtStoryCharacterDto toDto(DtStoryCharacter entity, boolean init) {
        if (entity == null) {
            return null;
        }

        DtStoryCharacterDto dto = new DtStoryCharacterDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setCard(entity.getCard());
        dto.setRelationScore(entity.getRelationScore());
        dto.setRelationLabel(entity.getRelationLabel());
        dto.setRelationReason(entity.getRelationReason());
        dto.setRelationWants(entity.getRelationWants());
        dto.setWhereabouts(entity.getWhereabouts());
        dto.setSecret(entity.getSecret());
        dto.setKnown(entity.getKnown());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setStory(DtStoryMapper.toDto(entity.getStory(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryCharacterDto> toDto(List<DtStoryCharacter> entityList, boolean init) {
        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryCharacterDto> dtoList = new ArrayList<>();
        for (DtStoryCharacter entity : entityList) {
            dtoList.add(toDto(entity, init));
        }
        return dtoList;
    }
}
