package com.cerouno.mythrift.games.ng.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * One piece of a story's world (docs/games/story/04-world-codex.md): a section of the creator's world (kind "section",
 * seq 0, in its original position), or an entry the story or the director added (a place, group, custom, lore...). core:
 * always sent to the narrator. tags: words to find it by, joined by " | ".
 */
@Entity
@Table(name = "dt_story_codex")
public class DtStoryCodex {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "story_id", nullable = false, referencedColumnName = "id")
    private DtStory story;

    @Column(name = "seq", nullable = false)
    private Integer seq;

    @Column(name = "entry", nullable = false, length = 150)
    private String entry;

    @Column(name = "kind", nullable = false, length = 40)
    private String kind;

    @Column(name = "tags", length = 500)
    private String tags;

    @Column(name = "body", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String body;

    @Column(name = "core", nullable = false)
    private Boolean core = false;

    @Column(name = "position", nullable = false)
    private Integer position = 0;

    /** world (the creator's), story (the memory step) or director. */
    @Column(name = "source", nullable = false, length = 20)
    private String source;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() { return id; }
    public DtStory getStory() { return story; }
    public void setStory(DtStory story) { this.story = story; }
    public Integer getSeq() { return seq; }
    public void setSeq(Integer seq) { this.seq = seq; }
    public String getEntry() { return entry; }
    public void setEntry(String entry) { this.entry = entry; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public Boolean getCore() { return core; }
    public void setCore(Boolean core) { this.core = core; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
