package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtInventoryDto;
import com.cerouno.mythrift.games.ng.entity.DtInventory;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtInventoryMapper {

    public static DtInventoryDto toDto(DtInventory entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtInventoryDto dto = new DtInventoryDto();
        dto.setId(entity.getId());
        dto.setQuantity(entity.getQuantity());
        dto.setSlot(entity.getSlot());
        dto.setDurability(entity.getDurability());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setCharacter(DtCharacterMapper.toDto(entity.getCharacter(), false));
            dto.setItem(DtItemMapper.toDto(entity.getItem(), false));
            dto.setStoredAt(DtLocationMapper.toDto(entity.getStoredAt(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        return dto;
    }

    public static List<DtInventoryDto> toDto(List<DtInventory> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtInventoryDto> dtoList = new ArrayList<>();

        for (DtInventory entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
