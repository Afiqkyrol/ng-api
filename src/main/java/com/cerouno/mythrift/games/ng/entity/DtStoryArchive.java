package com.cerouno.mythrift.games.ng.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * One record of what happened in a story, written by the memory step and never merged: a detailed summary with its people,
 * places, things and plain words to find it by, a kind and an importance (1 small to 5 life-changing). The retriever picks
 * the ones that matter to each turn (docs/games/story/03-archive.md). Lists are stored joined by " | ".
 */
@Entity
@Table(name = "dt_story_archive")
public class DtStoryArchive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "story_id", nullable = false, referencedColumnName = "id")
    private DtStory story;

    @Column(name = "seq", nullable = false)
    private Integer seq;

    @Column(name = "story_date", length = 40)
    private String storyDate;

    @Column(name = "day_number")
    private Integer dayNumber;

    @Column(name = "summary", nullable = false, length = 600)
    private String summary;

    @Column(name = "people", length = 500)
    private String people;

    @Column(name = "places", length = 300)
    private String places;

    @Column(name = "things", length = 300)
    private String things;

    @Column(name = "words", length = 300)
    private String words;

    @Column(name = "kind", length = 60)
    private String kind;

    @Column(name = "importance", nullable = false)
    private Integer importance = 1;

    /** The /askai turn that marked this record wrong, or null; a wrong record is never recalled. */
    @Column(name = "retracted_seq")
    private Integer retractedSeq;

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
    public String getStoryDate() { return storyDate; }
    public void setStoryDate(String storyDate) { this.storyDate = storyDate; }
    public Integer getDayNumber() { return dayNumber; }
    public void setDayNumber(Integer dayNumber) { this.dayNumber = dayNumber; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getPeople() { return people; }
    public void setPeople(String people) { this.people = people; }
    public String getPlaces() { return places; }
    public void setPlaces(String places) { this.places = places; }
    public String getThings() { return things; }
    public void setThings(String things) { this.things = things; }
    public String getWords() { return words; }
    public void setWords(String words) { this.words = words; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public Integer getImportance() { return importance; }
    public void setImportance(Integer importance) { this.importance = importance; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Integer getRetractedSeq() { return retractedSeq; }
    public void setRetractedSeq(Integer retractedSeq) { this.retractedSeq = retractedSeq; }
}
