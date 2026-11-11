package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtCharacterPowerDto {

    private Long id;
    private DtGameDto game;
    private DtCharacterDto character;
    private DtPowerDto power;
    private String learnedFrom;
    private Integer learnedTurn;
    private Integer cooldownLeft;
    private Integer usesToday;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtCharacterPowerDto() {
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

    public DtCharacterDto getCharacter() {
        return character;
    }

    public void setCharacter(DtCharacterDto character) {
        this.character = character;
    }

    public DtPowerDto getPower() {
        return power;
    }

    public void setPower(DtPowerDto power) {
        this.power = power;
    }

    public String getLearnedFrom() {
        return learnedFrom;
    }

    public void setLearnedFrom(String learnedFrom) {
        this.learnedFrom = learnedFrom;
    }

    public Integer getLearnedTurn() {
        return learnedTurn;
    }

    public void setLearnedTurn(Integer learnedTurn) {
        this.learnedTurn = learnedTurn;
    }

    public Integer getCooldownLeft() {
        return cooldownLeft;
    }

    public void setCooldownLeft(Integer cooldownLeft) {
        this.cooldownLeft = cooldownLeft;
    }

    public Integer getUsesToday() {
        return usesToday;
    }

    public void setUsesToday(Integer usesToday) {
        this.usesToday = usesToday;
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
