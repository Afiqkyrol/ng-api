package com.cerouno.mythrift.games.ng.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * How one person of a story is drawn (V47): body tags in every picture, intimate tags only where that part of them is
 * bare, the outfit they wear now, and the outfit they were first seen in (for their portrait).
 */
@Entity
@Table(name = "dt_story_look")
public class DtStoryLook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "story_id", nullable = false, updatable = false)
    private Long storyId;

    @Column(name = "character_id")
    private Long characterId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "sex", length = 10)
    private String sex;

    @Column(name = "adult", nullable = false)
    private Boolean adult = true;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "intimate", columnDefinition = "TEXT")
    private String intimate;

    @Column(name = "outfit", columnDefinition = "TEXT")
    private String outfit;

    @Column(name = "first_outfit", columnDefinition = "TEXT")
    private String firstOutfit;

    /** The player's own negative tags for this person: never drawn in their pictures. */
    @Column(name = "never_tags", columnDefinition = "TEXT")
    private String neverTags;

    /** The character LoRA giving this person their face (a name in the pool), kept for good. Null: tags only. */
    @Column(name = "lora_name", length = 100)
    private String loraName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "maintain_at")
    private LocalDateTime maintainAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @PreUpdate
    public void preUpdate() {
        this.maintainAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public DtStoryLook() {
    }

    public Long getId() {
        return id;
    }

    public Long getStoryId() {
        return storyId;
    }

    public void setStoryId(Long storyId) {
        this.storyId = storyId;
    }

    public Long getCharacterId() {
        return characterId;
    }

    public void setCharacterId(Long characterId) {
        this.characterId = characterId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public boolean isAdult() {
        return !Boolean.FALSE.equals(adult);
    }

    public void setAdult(Boolean adult) {
        this.adult = adult;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getIntimate() {
        return intimate;
    }

    public void setIntimate(String intimate) {
        this.intimate = intimate;
    }

    public String getOutfit() {
        return outfit;
    }

    public void setOutfit(String outfit) {
        this.outfit = outfit;
    }

    public String getFirstOutfit() {
        return firstOutfit;
    }

    public void setFirstOutfit(String firstOutfit) {
        this.firstOutfit = firstOutfit;
    }

    public String getNeverTags() {
        return neverTags;
    }

    public void setNeverTags(String neverTags) {
        this.neverTags = neverTags;
    }

    public String getLoraName() {
        return loraName;
    }

    public void setLoraName(String loraName) {
        this.loraName = loraName;
    }
}
