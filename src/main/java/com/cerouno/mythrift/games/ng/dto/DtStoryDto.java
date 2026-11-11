package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtStoryDto {

    private Long id;
    private String title;
    private String avatarName;
    private String avatarSex;
    private String avatarProfile;
    private String avatarPower;
    private String premise;
    private String worldState;
    private String writingStyle;
    private String replyLength;
    private String worldNotes;
    private Integer plannedAtSeq;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtStoryDto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAvatarName() {
        return avatarName;
    }

    public void setAvatarName(String avatarName) {
        this.avatarName = avatarName;
    }

    public String getAvatarSex() {
        return avatarSex;
    }

    public void setAvatarSex(String avatarSex) {
        this.avatarSex = avatarSex;
    }

    public String getAvatarProfile() {
        return avatarProfile;
    }

    public void setAvatarProfile(String avatarProfile) {
        this.avatarProfile = avatarProfile;
    }

    public String getAvatarPower() {
        return avatarPower;
    }

    public void setAvatarPower(String avatarPower) {
        this.avatarPower = avatarPower;
    }

    public String getPremise() {
        return premise;
    }

    public void setPremise(String premise) {
        this.premise = premise;
    }

    public String getWorldState() {
        return worldState;
    }

    public void setWorldState(String worldState) {
        this.worldState = worldState;
    }

    public String getWritingStyle() {
        return writingStyle;
    }

    public void setWritingStyle(String writingStyle) {
        this.writingStyle = writingStyle;
    }

    public String getReplyLength() {
        return replyLength;
    }

    public void setReplyLength(String replyLength) {
        this.replyLength = replyLength;
    }

    public String getWorldNotes() {
        return worldNotes;
    }

    public void setWorldNotes(String worldNotes) {
        this.worldNotes = worldNotes;
    }

    public Integer getPlannedAtSeq() {
        return plannedAtSeq;
    }

    public void setPlannedAtSeq(Integer plannedAtSeq) {
        this.plannedAtSeq = plannedAtSeq;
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
