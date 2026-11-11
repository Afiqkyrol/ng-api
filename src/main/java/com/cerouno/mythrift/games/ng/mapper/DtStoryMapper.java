package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtStoryDto;
import com.cerouno.mythrift.games.ng.entity.DtStory;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtStoryMapper {

    public static DtStoryDto toDto(DtStory entity, boolean init) {
        if (entity == null) {
            return null;
        }

        DtStoryDto dto = new DtStoryDto();
        dto.setId(entity.getId());
        dto.setTitle(entity.getTitle());
        dto.setAvatarName(entity.getAvatarName());
        dto.setAvatarSex(entity.getAvatarSex());
        dto.setAvatarProfile(entity.getAvatarProfile());
        dto.setAvatarPower(entity.getAvatarPower());
        dto.setPremise(entity.getPremise());
        dto.setWorldState(entity.getWorldState());
        dto.setWritingStyle(entity.getWritingStyle());
        dto.setReplyLength(entity.getReplyLength());
        dto.setWorldNotes(entity.getWorldNotes());
        dto.setPlannedAtSeq(entity.getPlannedAtSeq());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtStoryDto> toDto(List<DtStory> entityList, boolean init) {
        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtStoryDto> dtoList = new ArrayList<>();
        for (DtStory entity : entityList) {
            dtoList.add(toDto(entity, init));
        }
        return dtoList;
    }
}
