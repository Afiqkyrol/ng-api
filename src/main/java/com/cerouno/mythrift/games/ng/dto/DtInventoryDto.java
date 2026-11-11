package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtInventoryDto {

    private Long id;
    private DtGameDto game;
    private DtCharacterDto character;
    private DtItemDto item;
    private Integer quantity;
    private String slot;
    private Integer durability;
    private DtLocationDto storedAt;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtInventoryDto() {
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

    public DtItemDto getItem() {
        return item;
    }

    public void setItem(DtItemDto item) {
        this.item = item;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getSlot() {
        return slot;
    }

    public void setSlot(String slot) {
        this.slot = slot;
    }

    public Integer getDurability() {
        return durability;
    }

    public void setDurability(Integer durability) {
        this.durability = durability;
    }

    public DtLocationDto getStoredAt() {
        return storedAt;
    }

    public void setStoredAt(DtLocationDto storedAt) {
        this.storedAt = storedAt;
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
