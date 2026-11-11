package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "dt_story_thread")
public class DtStoryThread {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false, referencedColumnName = "id")
    private DtGame game;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "plan", columnDefinition = "TEXT")
    private String plan;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "started_turn")
    private Integer startedTurn;

    @Column(name = "updated_turn")
    private Integer updatedTurn;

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

    public DtStoryThread() {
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
