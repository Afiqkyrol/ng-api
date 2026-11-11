package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtQuestDto {

    private Long id;
    private DtGameDto game;
    private String title;
    private DtCharacterDto giver;
    private DtLocationDto location;
    private String rankCode;
    private String objective;
    private String reward;
    private Integer deadlineDay;
    private Integer postedDay;
    private String status;
    private Boolean guild;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtQuestDto() {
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public DtCharacterDto getGiver() {
        return giver;
    }

    public void setGiver(DtCharacterDto giver) {
        this.giver = giver;
    }

    public DtLocationDto getLocation() {
        return location;
    }

    public void setLocation(DtLocationDto location) {
        this.location = location;
    }

    public String getRankCode() {
        return rankCode;
    }

    public void setRankCode(String rankCode) {
        this.rankCode = rankCode;
    }

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }

    public String getReward() {
        return reward;
    }

    public void setReward(String reward) {
        this.reward = reward;
    }

    public Integer getPostedDay() {
        return postedDay;
    }

    public void setPostedDay(Integer postedDay) {
        this.postedDay = postedDay;
    }

    public Integer getDeadlineDay() {
        return deadlineDay;
    }

    public void setDeadlineDay(Integer deadlineDay) {
        this.deadlineDay = deadlineDay;
    }

    public Boolean getGuild() {
        return guild;
    }

    public void setGuild(Boolean guild) {
        this.guild = guild;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
