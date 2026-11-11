package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtStoryThreadDto {

    private Long id;
    private DtGameDto game;
    private String title;
    private String plan;
    private String status;
    private Integer startedTurn;
    private Integer updatedTurn;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtStoryThreadDto() {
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

    public String getPlan() {
        return plan;
    }

    public void setPlan(String plan) {
        this.plan = plan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getStartedTurn() {
        return startedTurn;
    }

    public void setStartedTurn(Integer startedTurn) {
        this.startedTurn = startedTurn;
    }

    public Integer getUpdatedTurn() {
        return updatedTurn;
    }

    public void setUpdatedTurn(Integer updatedTurn) {
        this.updatedTurn = updatedTurn;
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
