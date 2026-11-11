package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtEncounterEnemyDto;
import com.cerouno.mythrift.games.ng.entity.DtEncounterEnemy;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtEncounterEnemyMapper {

    public static DtEncounterEnemyDto toDto(DtEncounterEnemy entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtEncounterEnemyDto dto = new DtEncounterEnemyDto();
        dto.setId(entity.getId());
        dto.setLabel(entity.getLabel());
        dto.setHp(entity.getHp());
        dto.setMaxHp(entity.getMaxHp());
        dto.setActive(entity.getActive());
        dto.setTemplateCode(entity.getTemplateCode());
        dto.setMoraleState(entity.getMoraleState());
        dto.setInjuries(entity.getInjuries());
        dto.setStatuses(entity.getStatuses());
        dto.setHeadcount(entity.getHeadcount());
        dto.setStartHeadcount(entity.getStartHeadcount());
        dto.setChiefEnemyId(entity.getChiefEnemyId());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setMonster(DtMonsterMapper.toDto(entity.getMonster(), false));
            dto.setCorpseLocation(DtLocationMapper.toDto(entity.getCorpseLocation(), false));
            dto.setNpc(DtCharacterMapper.toDto(entity.getNpc(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        dto.setLevel(entity.getLevel());
        dto.setStats(entity.getStats());
        return dto;
    }

    public static List<DtEncounterEnemyDto> toDto(List<DtEncounterEnemy> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtEncounterEnemyDto> dtoList = new ArrayList<>();

        for (DtEncounterEnemy entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
