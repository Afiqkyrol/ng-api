package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtNpcKnowledgeDto {

    private Long id;
    private DtGameDto game;
    private DtCharacterDto npc;
    private DtStoryFactDto fact;
    private Integer learnedTurn;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtNpcKnowledgeDto() {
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

    public DtCharacterDto getNpc() {
        return npc;
    }

    public void setNpc(DtCharacterDto npc) {
        this.npc = npc;
    }

    public DtStoryFactDto getFact() {
        return fact;
    }

    public void setFact(DtStoryFactDto fact) {
        this.fact = fact;
    }

    public Integer getLearnedTurn() {
        return learnedTurn;
    }

    public void setLearnedTurn(Integer learnedTurn) {
        this.learnedTurn = learnedTurn;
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
