package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** One line said in his personal space (Cultivation Life chat), in a thread: "group" or "p:<card ids>". */
@Entity
@Table(name = "dt_story_chat")
public class DtStoryChat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "story_id", nullable = false, referencedColumnName = "id")
    private DtStory story;

    @Column(name = "thread", nullable = false, length = 100)
    private String thread;

    /** Who said it: the player's character's name, or the person's. */
    @Column(name = "speaker", nullable = false, length = 150)
    private String speaker;

    /** The person's card; null for the player's character. */
    @Column(name = "card_id")
    private Long cardId;

    @Column(name = "content", nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @Column(name = "day")
    private Integer day;

    @Column(name = "minute")
    private Integer minute;

    /** The story's last message when it was said (a rewind before it takes it back). */
    @Column(name = "seq", nullable = false)
    private Integer seq;

    /** The turn whose memory step saved it (his /leave); null while it isn't saved yet. */
    @Column(name = "kept_seq")
    private Integer keptSeq;

    /** The place it was said in (his home, a cave, a friend's house), so each place keeps its talks; null for old lines. */
    @Column(name = "place", length = 200)
    private String place;

    public String getPlace() {
        return place;
    }

    public void setPlace(String place) {
        this.place = place;
    }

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

    public DtStoryChat() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtStory getStory() {
        return story;
    }

    public void setStory(DtStory story) {
        this.story = story;
    }

    public String getThread() {
        return thread;
    }

    public void setThread(String thread) {
        this.thread = thread;
    }

    public String getSpeaker() {
        return speaker;
    }

    public void setSpeaker(String speaker) {
        this.speaker = speaker;
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getDay() {
        return day;
    }

    public void setDay(Integer day) {
        this.day = day;
    }

    public Integer getMinute() {
        return minute;
    }

    public void setMinute(Integer minute) {
        this.minute = minute;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public Integer getKeptSeq() {
        return keptSeq;
    }

    public void setKeptSeq(Integer keptSeq) {
        this.keptSeq = keptSeq;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
