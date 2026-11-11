package com.cerouno.ng_api.utility.dtoMapper;

import com.cerouno.ng_api.dto.DtStoryMemoryDto;
import com.cerouno.ng_api.entity.DtStoryMemory;
import com.cerouno.ng_api.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryMemoryMapper {

    public static DtStoryMemoryDto toDto(DtStoryMemory entity, boolean init) {
        if (entity == null) {
            return null;
        }

        DtStoryMemoryDto dto = new DtStoryMemoryDto();
        dto.setId(entity.getId());
        dto.setSeq(entity.getSeq());
        dto.setEntry(entity.getEntry());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setStory(DtStoryMapper.toDto(entity.getStory(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryMemoryDto> toDto(List<DtStoryMemory> entityList, boolean init) {
        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryMemoryDto> dtoList = new ArrayList<>();
        for (DtStoryMemory entity : entityList) {
            dtoList.add(toDto(entity, init));
        }
        return dtoList;
    }
}
