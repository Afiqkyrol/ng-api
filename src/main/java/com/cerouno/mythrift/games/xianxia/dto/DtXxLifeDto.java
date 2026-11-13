package com.cerouno.mythrift.games.xianxia.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtXxLifeDto {

    private Long id;
    private DtXxWorldDto world;
    private Integer number;
    private String status;
    private Integer bornDay;
    private Integer diedDay;
    private String cause;
    private String characterJson;
    private Integer merit;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtXxLifeDto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtXxWorldDto getWorld() {
        return world;
    }

    public void setWorld(DtXxWorldDto world) {
        this.world = world;
    }

    public Integer getNumber() {
        return number;
    }

    public void setNumber(Integer number) {
        this.number = number;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getBornDay() {
        return bornDay;
    }

    public void setBornDay(Integer bornDay) {
        this.bornDay = bornDay;
    }

    public Integer getDiedDay() {
        return diedDay;
    }

    public void setDiedDay(Integer diedDay) {
        this.diedDay = diedDay;
    }

    public String getCause() {
        return cause;
    }

    public void setCause(String cause) {
        this.cause = cause;
    }

    public String getCharacterJson() {
        return characterJson;
    }

    public void setCharacterJson(String characterJson) {
        this.characterJson = characterJson;
    }

    public Integer getMerit() {
        return merit;
    }

    public void setMerit(Integer merit) {
        this.merit = merit;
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
