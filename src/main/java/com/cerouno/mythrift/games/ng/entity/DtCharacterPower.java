package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "dt_character_power")
public class DtCharacterPower {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false, referencedColumnName = "id")
    private DtGame game;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "character_id", nullable = false, referencedColumnName = "id")
    private DtCharacter character;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "power_id", nullable = false, referencedColumnName = "id")
    private DtPower power;

    @Column(name = "learned_from", length = 30)
    private String learnedFrom;

    @Column(name = "learned_turn")
    private Integer learnedTurn;

    @Column(name = "cooldown_left", nullable = false)
    private Integer cooldownLeft;

    @Column(name = "uses_today", nullable = false)
    private Integer usesToday;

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

    public DtCharacterPower() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtGame getGame() {
        return game;
    }

    public void setGame(DtGame game) {
        this.game = game;
    }

    public DtCharacter getCharacter() {
        return character;
    }

    public void setCharacter(DtCharacter character) {
        this.character = character;
    }

    public DtPower getPower() {
        return power;
    }

    public void setPower(DtPower power) {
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
