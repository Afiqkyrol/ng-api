package com.cerouno.mythrift.games.ng.mapper;

import com.cerouno.mythrift.core.mapper.DtUserMapper;

import com.cerouno.mythrift.games.ng.dto.DtCharacterDto;
import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.core.utility.DateTimeHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DtCharacterMapper {

    public static DtCharacterDto toDto(DtCharacter entity, boolean init) {

        if (entity == null) {
            return null;
        }

        DtCharacterDto dto = new DtCharacterDto();
        dto.setId(entity.getId());
        dto.setIsPlayer(entity.getIsPlayer());
        dto.setName(entity.getName());
        dto.setSex(entity.getSex());
        dto.setAge(entity.getAge());
        dto.setBloodRelatedToAvatar(entity.getBloodRelatedToAvatar());
        dto.setAppearance(entity.getAppearance());
        dto.setLikes(entity.getLikes());
        dto.setDislikes(entity.getDislikes());
        dto.setPersonality(entity.getPersonality());
        dto.setRomanceAttitude(entity.getRomanceAttitude());
        dto.setOccupation(entity.getOccupation());
        dto.setStatus(entity.getStatus());
        dto.setIsCompanion(entity.getIsCompanion());
        dto.setSceneAlly(entity.getSceneAlly());
        dto.setLevel(entity.getLevel());
        dto.setXp(entity.getXp());
        dto.setStrStat(entity.getStrStat());
        dto.setDexStat(entity.getDexStat());
        dto.setVitStat(entity.getVitStat());
        dto.setIntStat(entity.getIntStat());
        dto.setAgiStat(entity.getAgiStat());
        dto.setLukStat(entity.getLukStat());
        dto.setUnspentPoints(entity.getUnspentPoints());
        dto.setHp(entity.getHp());
        dto.setMp(entity.getMp());
        dto.setStamina(entity.getStamina());
        dto.setMoneyCp(entity.getMoneyCp());
        dto.setStartingSkill(entity.getStartingSkill());
        dto.setSoulWeapon(entity.getSoulWeapon());
        dto.setAwakeSinceMinute(entity.getAwakeSinceMinute());
        dto.setFedUntilMinute(entity.getFedUntilMinute());
        dto.setCardTier(entity.getCardTier());
        dto.setCardWritten(entity.getCardWritten());
        dto.setVoice(entity.getVoice());
        dto.setWantText(entity.getWantText());
        dto.setFearText(entity.getFearText());
        dto.setWontDo(entity.getWontDo());
        dto.setUnderPressure(entity.getUnderPressure());
        dto.setWhenLosing(entity.getWhenLosing());
        dto.setBreaksWhen(entity.getBreaksWhen());
        dto.setLosingAction(entity.getLosingAction());
        dto.setSecret(entity.getSecret());
        dto.setWound(entity.getWound());
        dto.setInjuries(entity.getInjuries());
        dto.setGear(entity.getGear());
        dto.setMood(entity.getMood());
        dto.setMoodTag(entity.getMoodTag());
        dto.setCallsAvatar(entity.getCallsAvatar());
        dto.setOffscreenNote(entity.getOffscreenNote());
        dto.setAvatarTheory(entity.getAvatarTheory());
        dto.setInScene(entity.getInScene());
        dto.setSceneCount(entity.getSceneCount());
        dto.setIsTraveling(entity.getIsTraveling());
        dto.setCreatedAt(DateTimeHelper.toCurrentTimeZone(entity.getCreatedAt()));
        dto.setMaintainAt(DateTimeHelper.toCurrentTimeZone(entity.getMaintainAt()));

        if (init) {
            dto.setGame(DtGameMapper.toDto(entity.getGame(), false));
            dto.setLocation(DtLocationMapper.toDto(entity.getLocation(), false));
            dto.setCreatedBy(DtUserMapper.toDto(entity.getCreatedBy(), false));
            dto.setMaintainBy(DtUserMapper.toDto(entity.getMaintainBy(), false));
        }

        dto.setHiddenStrength(entity.getHiddenStrength());
        return dto;
    }

    public static List<DtCharacterDto> toDto(List<DtCharacter> entityList, boolean init) {

        if (entityList == null || entityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<DtCharacterDto> dtoList = new ArrayList<>();

        for (DtCharacter entity : entityList) {
            dtoList.add(toDto(entity, init));
        }

        return dtoList;
    }
}
