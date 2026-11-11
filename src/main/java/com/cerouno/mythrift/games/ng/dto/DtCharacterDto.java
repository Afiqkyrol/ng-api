package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtCharacterDto {

    private Long id;
    private DtGameDto game;
    private Boolean isPlayer;
    private String name;
    private String sex;
    private Integer age;
    private Boolean bloodRelatedToAvatar;
    private String appearance;
    private String likes;
    private String dislikes;
    private String personality;
    private String romanceAttitude;
    private String occupation;
    private DtLocationDto location;
    private String status;
    private Boolean isCompanion;
    private Boolean sceneAlly;
    private Integer level;
    private Integer xp;
    private Integer strStat;
    private Integer dexStat;
    private Integer vitStat;
    private Integer intStat;
    private Integer agiStat;
    private Integer lukStat;
    private Integer unspentPoints;
    private Integer hp;
    private Integer mp;
    private Integer stamina;
    private Long moneyCp;
    private String startingSkill;
    private String soulWeapon;
    private Long awakeSinceMinute;
    private Long fedUntilMinute;
    private String cardTier;
    private Boolean cardWritten;
    private String voice;
    private String wantText;
    private String fearText;
    private String wontDo;
    private String underPressure;
    private String whenLosing;
    private String breaksWhen;
    private String losingAction;
    private String secret;
    private String wound;
    private String injuries;
    private String gear;
    private Boolean hiddenStrength;
    private String mood;
    private String moodTag;
    private String callsAvatar;
    private String offscreenNote;
    private String avatarTheory;
    private Boolean inScene;
    private Integer sceneCount;
    private Boolean isTraveling;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtCharacterDto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtGameDto getGame() {
        return game;
    }

    public void setGame(DtGameDto game) {
        this.game = game;
    }

    public Boolean getIsPlayer() {
        return isPlayer;
    }

    public void setIsPlayer(Boolean isPlayer) {
        this.isPlayer = isPlayer;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public Boolean getBloodRelatedToAvatar() {
        return bloodRelatedToAvatar;
    }

    public void setBloodRelatedToAvatar(Boolean bloodRelatedToAvatar) {
        this.bloodRelatedToAvatar = bloodRelatedToAvatar;
    }

    public String getAppearance() {
        return appearance;
    }

    public void setAppearance(String appearance) {
        this.appearance = appearance;
    }

    public String getLikes() {
        return likes;
    }

    public void setLikes(String likes) {
        this.likes = likes;
    }

    public String getDislikes() {
        return dislikes;
    }

    public void setDislikes(String dislikes) {
        this.dislikes = dislikes;
    }

    public String getPersonality() {
        return personality;
    }

    public void setPersonality(String personality) {
        this.personality = personality;
    }

    public String getRomanceAttitude() {
        return romanceAttitude;
    }

    public void setRomanceAttitude(String romanceAttitude) {
        this.romanceAttitude = romanceAttitude;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public DtLocationDto getLocation() {
        return location;
    }

    public void setLocation(DtLocationDto location) {
        this.location = location;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getIsCompanion() {
        return isCompanion;
    }

    public void setIsCompanion(Boolean isCompanion) {
        this.isCompanion = isCompanion;
    }

    public Boolean getSceneAlly() {
        return sceneAlly;
    }

    public void setSceneAlly(Boolean sceneAlly) {
        this.sceneAlly = sceneAlly;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public Integer getXp() {
        return xp;
    }

    public void setXp(Integer xp) {
        this.xp = xp;
    }

    public Integer getStrStat() {
        return strStat;
    }

    public void setStrStat(Integer strStat) {
        this.strStat = strStat;
    }

    public Integer getDexStat() {
        return dexStat;
    }

    public void setDexStat(Integer dexStat) {
        this.dexStat = dexStat;
    }

    public Integer getVitStat() {
        return vitStat;
    }

    public void setVitStat(Integer vitStat) {
        this.vitStat = vitStat;
    }

    public Integer getIntStat() {
        return intStat;
    }

    public void setIntStat(Integer intStat) {
        this.intStat = intStat;
    }

    public Integer getAgiStat() {
        return agiStat;
    }

    public void setAgiStat(Integer agiStat) {
        this.agiStat = agiStat;
    }

    public Integer getLukStat() {
        return lukStat;
    }

    public void setLukStat(Integer lukStat) {
        this.lukStat = lukStat;
    }

    public Integer getUnspentPoints() {
        return unspentPoints;
    }

    public void setUnspentPoints(Integer unspentPoints) {
        this.unspentPoints = unspentPoints;
    }

    public Integer getHp() {
        return hp;
    }

    public void setHp(Integer hp) {
        this.hp = hp;
    }

    public Integer getMp() {
        return mp;
    }

    public void setMp(Integer mp) {
        this.mp = mp;
    }

    public Integer getStamina() {
        return stamina;
    }

    public void setStamina(Integer stamina) {
        this.stamina = stamina;
    }

    public Long getMoneyCp() {
        return moneyCp;
    }

    public void setMoneyCp(Long moneyCp) {
        this.moneyCp = moneyCp;
    }

    public String getStartingSkill() {
        return startingSkill;
    }

    public void setStartingSkill(String startingSkill) {
        this.startingSkill = startingSkill;
    }

    public String getSoulWeapon() {
        return soulWeapon;
    }

    public void setSoulWeapon(String soulWeapon) {
        this.soulWeapon = soulWeapon;
    }

    public Long getAwakeSinceMinute() {
        return awakeSinceMinute;
    }

    public void setAwakeSinceMinute(Long awakeSinceMinute) {
        this.awakeSinceMinute = awakeSinceMinute;
    }

    public Long getFedUntilMinute() {
        return fedUntilMinute;
    }

    public void setFedUntilMinute(Long fedUntilMinute) {
        this.fedUntilMinute = fedUntilMinute;
    }

    public DtUserDto getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(DtUserDto createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public DtUserDto getMaintainBy() {
        return maintainBy;
    }

    public void setMaintainBy(DtUserDto maintainBy) {
        this.maintainBy = maintainBy;
    }

    public LocalDateTime getMaintainAt() {
        return maintainAt;
    }

    public void setMaintainAt(LocalDateTime maintainAt) {
        this.maintainAt = maintainAt;
    }

    public String getCardTier() {
        return cardTier;
    }

    public void setCardTier(String cardTier) {
        this.cardTier = cardTier;
    }

    public Boolean getCardWritten() {
        return cardWritten;
    }

    public void setCardWritten(Boolean cardWritten) {
        this.cardWritten = cardWritten;
    }

    public String getVoice() {
        return voice;
    }

    public void setVoice(String voice) {
        this.voice = voice;
    }

    public String getWantText() {
        return wantText;
    }

    public void setWantText(String wantText) {
        this.wantText = wantText;
    }

    public String getFearText() {
        return fearText;
    }

    public void setFearText(String fearText) {
        this.fearText = fearText;
    }

    public String getWontDo() {
        return wontDo;
    }

    public void setWontDo(String wontDo) {
        this.wontDo = wontDo;
    }

    public String getUnderPressure() {
        return underPressure;
    }

    public void setUnderPressure(String underPressure) {
        this.underPressure = underPressure;
    }

    public String getWhenLosing() {
        return whenLosing;
    }

    public void setWhenLosing(String whenLosing) {
        this.whenLosing = whenLosing;
    }

    public String getBreaksWhen() {
        return breaksWhen;
    }

    public void setBreaksWhen(String breaksWhen) {
        this.breaksWhen = breaksWhen;
    }

    public String getLosingAction() {
        return losingAction;
    }

    public void setLosingAction(String losingAction) {
        this.losingAction = losingAction;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public Boolean getHiddenStrength() {
        return hiddenStrength;
    }

    public void setHiddenStrength(Boolean hiddenStrength) {
        this.hiddenStrength = hiddenStrength;
    }

    public String getGear() {
        return gear;
    }

    public void setGear(String gear) {
        this.gear = gear;
    }

    public String getInjuries() {
        return injuries;
    }

    public void setInjuries(String injuries) {
        this.injuries = injuries;
    }

    public String getWound() {
        return wound;
    }

    public void setWound(String wound) {
        this.wound = wound;
    }

    public String getMood() {
        return mood;
    }

    public void setMood(String mood) {
        this.mood = mood;
    }

    public String getMoodTag() {
        return moodTag;
    }

    public void setMoodTag(String moodTag) {
        this.moodTag = moodTag;
    }

    public String getCallsAvatar() {
        return callsAvatar;
    }

    public void setCallsAvatar(String callsAvatar) {
        this.callsAvatar = callsAvatar;
    }

    public String getAvatarTheory() {
        return avatarTheory;
    }

    public void setAvatarTheory(String avatarTheory) {
        this.avatarTheory = avatarTheory;
    }

    public String getOffscreenNote() {
        return offscreenNote;
    }

    public void setOffscreenNote(String offscreenNote) {
        this.offscreenNote = offscreenNote;
    }

    public Boolean getInScene() {
        return inScene;
    }

    public void setInScene(Boolean inScene) {
        this.inScene = inScene;
    }

    public Integer getSceneCount() {
        return sceneCount;
    }

    public void setSceneCount(Integer sceneCount) {
        this.sceneCount = sceneCount;
    }

    public Boolean getIsTraveling() {
        return isTraveling;
    }

    public void setIsTraveling(Boolean isTraveling) {
        this.isTraveling = isTraveling;
    }
}
