package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "dt_story")
public class DtStory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "avatar_name", nullable = false)
    private String avatarName;

    @Column(name = "avatar_sex", nullable = false)
    private String avatarSex;

    /** The ready-made story this was started from (StoryPresets key), or null for a custom one. */
    @Column(name = "preset", length = 40)
    private String preset;

    @Column(name = "avatar_profile", columnDefinition = "TEXT")
    private String avatarProfile;

    @Column(name = "avatar_power", columnDefinition = "TEXT")
    private String avatarPower;

    @Column(name = "premise", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String premise;

    /** Run by the AI and the database only, with no code game rules (from the preset, docs/games/story/05-ai-only.md). */
    @Column(name = "ai_only", nullable = false)
    private Boolean aiOnly = false;

    /** True for games started after character LoRAs came in (2026-11-26): their women get a fixed LoRA face. */
    @Column(name = "lora_faces", nullable = false)
    private Boolean loraFaces = false;

    /** What only the director may know of a world generated when the game started (people's hidden aims, schemes). */
    @Column(name = "world_secrets", columnDefinition = "MEDIUMTEXT")
    private String worldSecrets;

    @Column(name = "world_state", columnDefinition = "LONGTEXT")
    private String worldState;

    @Column(name = "writing_style")
    private String writingStyle;

    @Column(name = "reply_length")
    private String replyLength;

    @Column(name = "world_notes", columnDefinition = "TEXT")
    private String worldNotes;

    /** The Gemini model this story runs on; null means the default. */
    @Column(name = "ai_model", length = 60)
    private String aiModel;

    /** StoryDtos.StoryExtras as JSON: status card, guild board, active contract, hidden arc. */
    @Column(name = "extras", columnDefinition = "LONGTEXT")
    private String extras;

    /** Written only by DtStoryRepository.setPlannedAtSeq, so saving a story loaded earlier can't undo the background plotter. */
    @Column(name = "planned_at_seq", insertable = false, updatable = false)
    private Integer plannedAtSeq;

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

    public DtStory() {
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

    public String getPreset() {
        return preset;
    }

    public void setPreset(String preset) {
        this.preset = preset;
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

    public boolean isAiOnly() {
        return Boolean.TRUE.equals(aiOnly);
    }

    public void setAiOnly(Boolean aiOnly) {
        this.aiOnly = aiOnly;
    }

    public boolean isLoraFaces() {
        return Boolean.TRUE.equals(loraFaces);
    }

    public void setLoraFaces(Boolean loraFaces) {
        this.loraFaces = loraFaces;
    }

    public String getWorldSecrets() {
        return worldSecrets;
    }

    public void setWorldSecrets(String worldSecrets) {
        this.worldSecrets = worldSecrets;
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

    public String getExtras() {
        return extras;
    }

    public void setExtras(String extras) {
        this.extras = extras;
    }

    public String getAiModel() {
        return aiModel;
    }

    public void setAiModel(String aiModel) {
        this.aiModel = aiModel;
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
