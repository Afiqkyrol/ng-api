package com.cerouno.mythrift.games.xianxia.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** One life in a world; its character sheet is one JSON column. */
@Entity
@Table(name = "dt_xx_life")
public class DtXxLife {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "world_id", nullable = false, referencedColumnName = "id")
    private DtXxWorld world;

    @Column(name = "number", nullable = false)
    private Integer number;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "born_day", nullable = false)
    private Integer bornDay;

    @Column(name = "died_day")
    private Integer diedDay;

    @Column(name = "cause", length = 50)
    private String cause;

    @Column(name = "character_json", nullable = false, columnDefinition = "LONGTEXT")
    private String characterJson;

    @Column(name = "merit", nullable = false)
    private Integer merit;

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

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @PreUpdate
    public void preUpdate() {
        this.maintainAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public DtXxLife() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtXxWorld getWorld() {
        return world;
    }

    public void setWorld(DtXxWorld world) {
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
