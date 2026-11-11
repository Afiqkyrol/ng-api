package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtEncounterEnemyDto {

    private Long id;
    private DtGameDto game;
    private DtMonsterDto monster;
    private String label;
    private Integer hp;
    private Integer maxHp;
    private Boolean active;
    private DtLocationDto corpseLocation;
    private String templateCode;
    private String moraleState;
    private String injuries;
    private String statuses;
    private Integer level;
    private String stats;
    private Integer headcount;
    private Integer startHeadcount;
    private Long chiefEnemyId;
    private DtCharacterDto npc;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtEncounterEnemyDto() {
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

    public DtMonsterDto getMonster() {
        return monster;
    }

    public void setMonster(DtMonsterDto monster) {
        this.monster = monster;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Integer getHp() {
        return hp;
    }

    public void setHp(Integer hp) {
        this.hp = hp;
    }

    public Integer getMaxHp() {
        return maxHp;
    }

    public void setMaxHp(Integer maxHp) {
        this.maxHp = maxHp;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public DtLocationDto getCorpseLocation() {
        return corpseLocation;
    }

    public void setCorpseLocation(DtLocationDto corpseLocation) {
        this.corpseLocation = corpseLocation;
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

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getStats() {
        return stats;
    }

    public void setStats(String stats) {
        this.stats = stats;
    }

    public String getStatuses() {
        return statuses;
    }

    public void setStatuses(String statuses) {
        this.statuses = statuses;
    }

    public String getInjuries() {
        return injuries;
    }

    public void setInjuries(String injuries) {
        this.injuries = injuries;
    }

    public Integer getHeadcount() {
        return headcount;
    }

    public void setHeadcount(Integer headcount) {
        this.headcount = headcount;
    }

    public Integer getStartHeadcount() {
        return startHeadcount;
    }

    public void setStartHeadcount(Integer startHeadcount) {
        this.startHeadcount = startHeadcount;
    }

    public Long getChiefEnemyId() {
        return chiefEnemyId;
    }

    public void setChiefEnemyId(Long chiefEnemyId) {
        this.chiefEnemyId = chiefEnemyId;
    }

    public String getMoraleState() {
        return moraleState;
    }

    public void setMoraleState(String moraleState) {
        this.moraleState = moraleState;
    }

    public DtCharacterDto getNpc() {
        return npc;
    }

    public void setNpc(DtCharacterDto npc) {
        this.npc = npc;
    }
}
