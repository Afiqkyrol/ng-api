package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "dt_active_status")
public class DtActiveStatus {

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
    @JoinColumn(name = "status_effect_id", nullable = false, referencedColumnName = "id")
    private DtStatusEffect statusEffect;

    @Column(name = "turns_left", nullable = false)
    private Integer turnsLeft;

    @Column(name = "stacks", nullable = false)
    private Integer stacks;

    @Column(name = "damage_per_turn")
    private Integer damagePerTurn;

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

    public DtActiveStatus() {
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

    public DtStatusEffect getStatusEffect() {
        return statusEffect;
    }

    public void setStatusEffect(DtStatusEffect statusEffect) {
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
