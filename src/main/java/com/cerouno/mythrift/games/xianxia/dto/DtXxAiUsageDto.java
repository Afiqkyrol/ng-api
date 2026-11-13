package com.cerouno.mythrift.games.xianxia.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtXxAiUsageDto {

    private Long id;
    private DtXxWorldDto world;
    private DtXxSceneDto scene;
    private String role;
    private String model;
    private Long inputTokens;
    private Long outputTokens;
    private Long cacheReadTokens;
    private Long cacheWriteTokens;
    private Long costMicroUsd;
    private Long durationMs;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtXxAiUsageDto() {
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

    public DtXxSceneDto getScene() {
        return scene;
    }

    public void setScene(DtXxSceneDto scene) {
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
