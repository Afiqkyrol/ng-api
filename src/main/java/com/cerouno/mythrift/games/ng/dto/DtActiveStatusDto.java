package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtActiveStatusDto {

    private Long id;
    private DtGameDto game;
    private DtCharacterDto character;
    private DtStatusEffectDto statusEffect;
    private Integer turnsLeft;
    private Integer stacks;
    private Integer damagePerTurn;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtActiveStatusDto() {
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

    public DtStatusEffectDto getStatusEffect() {
        return statusEffect;
    }

    public void setStatusEffect(DtStatusEffectDto statusEffect) {
        this.statusEffect = statusEffect;
    }

    public Integer getTurnsLeft() {
        return turnsLeft;
    }

    public void setTurnsLeft(Integer turnsLeft) {
        this.turnsLeft = turnsLeft;
    }

    public Integer getDamagePerTurn() {
        return damagePerTurn;
    }

    public void setDamagePerTurn(Integer damagePerTurn) {
        this.damagePerTurn = damagePerTurn;
    }

    public Integer getStacks() {
        return stacks;
    }

    public void setStacks(Integer stacks) {
        this.stacks = stacks;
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
