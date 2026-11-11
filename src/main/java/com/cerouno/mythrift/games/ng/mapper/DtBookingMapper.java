package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtBookingDto;
import com.cerouno.mythrift.games.ng.entity.DtBooking;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtBookingMapper {

    public static DtBookingDto toDto(DtBooking entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtBookingDto dto = new DtBookingDto();
        dto.setId(entity.getId());
        dto.setLabel(entity.getLabel());
        dto.setStartDay(entity.getStartDay());
        dto.setEndDay(entity.getEndDay());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setLocation(DtLocationMapper.toDto(entity.getLocation(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtBookingDto> toDto(List<DtBooking> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtBookingDto> dtoList = new ArrayList<>();

        for (DtBooking entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
