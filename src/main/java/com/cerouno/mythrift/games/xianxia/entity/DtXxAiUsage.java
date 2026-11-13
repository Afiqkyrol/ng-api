package com.cerouno.mythrift.games.xianxia.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** What one narrator call used and cost (docs/games/xianxia/13-events-and-narrator.md). Rows outlive a deleted world. */
@Entity
@Table(name = "dt_xx_ai_usage")
public class DtXxAiUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "world_id", nullable = true, referencedColumnName = "id")
    private DtXxWorld world;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scene_id", nullable = true, referencedColumnName = "id")
    private DtXxScene scene;

    @Column(name = "role", nullable = false, length = 30)
    private String role;

    @Column(name = "model", nullable = false, length = 50)
    private String model;

    @Column(name = "input_tokens", nullable = false)
    private Long inputTokens;

    @Column(name = "output_tokens", nullable = false)
    private Long outputTokens;

    @Column(name = "cache_read_tokens", nullable = false)
    private Long cacheReadTokens;

    @Column(name = "cache_write_tokens", nullable = false)
    private Long cacheWriteTokens;

    @Column(name = "cost_micro_usd", nullable = false)
    private Long costMicroUsd;

    @Column(name = "duration_ms")
    private Long durationMs;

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

    public DtXxAiUsage() {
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

    public DtXxScene getScene() {
        return scene;
    }

    public void setScene(DtXxScene scene) {
        this.scene = scene;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Long getInputTokens() {
        return inputTokens;
    }

    public void setInputTokens(Long inputTokens) {
        this.inputTokens = inputTokens;
    }

    public Long getOutputTokens() {
        return outputTokens;
    }

    public void setOutputTokens(Long outputTokens) {
        this.outputTokens = outputTokens;
    }

    public Long getCacheReadTokens() {
        return cacheReadTokens;
    }

    public void setCacheReadTokens(Long cacheReadTokens) {
        this.cacheReadTokens = cacheReadTokens;
    }

    public Long getCacheWriteTokens() {
        return cacheWriteTokens;
    }

    public void setCacheWriteTokens(Long cacheWriteTokens) {
        this.cacheWriteTokens = cacheWriteTokens;
    }

    public Long getCostMicroUsd() {
        return costMicroUsd;
    }

    public void setCostMicroUsd(Long costMicroUsd) {
        this.costMicroUsd = costMicroUsd;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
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
