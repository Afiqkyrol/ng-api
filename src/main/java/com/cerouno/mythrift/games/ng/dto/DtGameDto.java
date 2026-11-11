package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtGameDto {

    private Long id;
    private DtCharacterDto avatar;
    private Integer gameDay;
    private Integer gameMinute;
    private Integer turnNumber;
    private Boolean isGameOver;
    private Integer fame;
    private String guildRank;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtGameDto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtCharacterDto getAvatar() {
        return avatar;
    }

    public void setAvatar(DtCharacterDto avatar) {
        this.avatar = avatar;
    }

    public Integer getGameDay() {
        return gameDay;
    }

    public void setGameDay(Integer gameDay) {
        this.gameDay = gameDay;
    }

    public Integer getGameMinute() {
        return gameMinute;
    }

    public void setGameMinute(Integer gameMinute) {
        this.gameMinute = gameMinute;
    }

    public Integer getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(Integer turnNumber) {
        this.turnNumber = turnNumber;
    }

    public Boolean getIsGameOver() {
        return isGameOver;
    }

    public void setIsGameOver(Boolean isGameOver) {
        this.isGameOver = isGameOver;
    }

    public String getGuildRank() {
        return guildRank;
    }

    public void setGuildRank(String guildRank) {
        this.guildRank = guildRank;
    }

    public Integer getFame() {
        return fame;
    }

    public void setFame(Integer fame) {
        this.fame = fame;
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
}
