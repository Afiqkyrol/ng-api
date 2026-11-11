package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "dt_character")
public class DtCharacter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false, referencedColumnName = "id")
    private DtGame game;

    @Column(name = "is_player", nullable = false)
    private Boolean isPlayer;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "sex", length = 10)
    private String sex;

    @Column(name = "age")
    private Integer age;

    @Column(name = "blood_related_to_avatar", nullable = false)
    private Boolean bloodRelatedToAvatar;

    @Column(name = "appearance", columnDefinition = "TEXT")
    private String appearance;

    @Column(name = "likes", columnDefinition = "TEXT")
    private String likes;

    @Column(name = "dislikes", columnDefinition = "TEXT")
    private String dislikes;

    @Column(name = "personality", length = 100)
    private String personality;

    @Column(name = "romance_attitude", length = 20)
    private String romanceAttitude;

    @Column(name = "occupation", length = 255)
    private String occupation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", referencedColumnName = "id")
    private DtLocation location;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "is_companion", nullable = false)
    private Boolean isCompanion;

    @Column(name = "scene_ally", nullable = false)
    private Boolean sceneAlly;

    @Column(name = "level", nullable = false)
    private Integer level;

    @Column(name = "xp", nullable = false)
    private Integer xp;

    @Column(name = "str_stat", nullable = false)
    private Integer strStat;

    @Column(name = "dex_stat", nullable = false)
    private Integer dexStat;

    @Column(name = "vit_stat", nullable = false)
    private Integer vitStat;

    @Column(name = "int_stat", nullable = false)
    private Integer intStat;

    @Column(name = "agi_stat", nullable = false)
    private Integer agiStat;

    @Column(name = "luk_stat", nullable = false)
    private Integer lukStat;

    @Column(name = "unspent_points", nullable = false)
    private Integer unspentPoints;

    @Column(name = "hp", nullable = false)
    private Integer hp;

    @Column(name = "mp", nullable = false)
    private Integer mp;

    @Column(name = "stamina", nullable = false)
    private Integer stamina;

    @Column(name = "money_cp", nullable = false)
    private Long moneyCp;

    @Column(name = "starting_skill", length = 50)
    private String startingSkill;

    @Column(name = "soul_weapon", length = 50)
    private String soulWeapon;

    @Column(name = "awake_since_minute")
    private Long awakeSinceMinute;

    @Column(name = "fed_until_minute")
    private Long fedUntilMinute;

    @Column(name = "card_tier", nullable = false, length = 20)
    private String cardTier = "background";

    @Column(name = "card_written", nullable = false)
    private Boolean cardWritten = true;

    @Column(name = "voice", columnDefinition = "TEXT")
    private String voice;

    @Column(name = "want_text", columnDefinition = "TEXT")
    private String wantText;

    @Column(name = "fear_text", columnDefinition = "TEXT")
    private String fearText;

    @Column(name = "wont_do", columnDefinition = "TEXT")
    private String wontDo;

    @Column(name = "under_pressure", columnDefinition = "TEXT")
    private String underPressure;

    @Column(name = "when_losing", columnDefinition = "TEXT")
    private String whenLosing;

    @Column(name = "breaks_when", length = 20)
    private String breaksWhen;

    @Column(name = "losing_action", length = 20)
    private String losingAction;

    @Column(name = "secret", columnDefinition = "TEXT")
    private String secret;

    @Column(name = "wound", columnDefinition = "TEXT")
    private String wound;

    /** Limbs this person has lost for good, read through the Limbs class. */
    @Column(name = "injuries", length = 255)
    private String injuries;

    @Column(name = "gear", length = 255)
    private String gear;

    @Column(name = "hidden_strength")
    private Boolean hiddenStrength;

    @Column(name = "mood", columnDefinition = "TEXT")
    private String mood;

    @Column(name = "mood_tag", length = 20)
    private String moodTag;

    @Column(name = "calls_avatar", length = 255)
    private String callsAvatar;

    @Column(name = "offscreen_note", columnDefinition = "TEXT")
    private String offscreenNote;

    @Column(name = "avatar_theory", columnDefinition = "TEXT")
    private String avatarTheory;

    @Column(name = "in_scene", nullable = false)
    private Boolean inScene = false;

    @Column(name = "scene_count", nullable = false)
    private Integer sceneCount = 0;

    @Column(name = "is_traveling", nullable = false)
    private Boolean isTraveling = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", updatable = false, referencedColumnName = "id")
    private DtUser createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "maintain_by", insertable = false, referencedColumnName = "id")
    private DtUser maintainBy;

    @Column(name = "maintain_at", insertable = false)
    private LocalDateTime maintainAt;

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

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @PreUpdate
    public void preUpdate() {
        this.maintainAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public DtCharacter() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtGame getGame() {
        return game;
    }

    public void setGame(DtGame game) {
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

    public DtLocation getLocation() {
        return location;
    }

    public void setLocation(DtLocation location) {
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

    public DtUser getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(DtUser createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public DtUser getMaintainBy() {
        return maintainBy;
    }

    public void setMaintainBy(DtUser maintainBy) {
        this.maintainBy = maintainBy;
    }

    public LocalDateTime getMaintainAt() {
        return maintainAt;
    }

    public void setMaintainAt(LocalDateTime maintainAt) {
        this.maintainAt = maintainAt;
    }
}
