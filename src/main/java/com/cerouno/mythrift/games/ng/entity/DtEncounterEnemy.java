package com.cerouno.mythrift.games.ng.entity;

import com.cerouno.mythrift.core.entity.DtUser;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "dt_encounter_enemy")
public class DtEncounterEnemy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false, referencedColumnName = "id")
    private DtGame game;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "monster_id", nullable = false, referencedColumnName = "id")
    private DtMonster monster;

    @Column(name = "label", nullable = false, length = 255)
    private String label;

    @Column(name = "hp", nullable = false)
    private Integer hp;

    @Column(name = "max_hp", nullable = false)
    private Integer maxHp;

    @Column(name = "active", nullable = false)
    private Boolean active;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corpse_location_id", referencedColumnName = "id")
    private DtLocation corpseLocation;

    @Column(name = "template_code", length = 40)
    private String templateCode;

    @Column(name = "morale_state", nullable = false, length = 20)
    private String moraleState = "fighting";

    /** Set only on an army or crowd that fights as one body: how many are still alive. Null for a single enemy. */
    @Column(name = "headcount")
    private Integer headcount;

    @Column(name = "start_headcount")
    private Integer startHeadcount;

    /** The enemy whose fall makes this crowd collapse. */
    @Column(name = "chief_enemy_id")
    private Long chiefEnemyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "npc_id", referencedColumnName = "id")
    private DtCharacter npc;

    /** Limbs the avatar has taken, read through the Limbs class. Null for a whole enemy. */
    @Column(name = "injuries", length = 255)
    private String injuries;

    @Column(name = "statuses", length = 255)
    private String statuses;

    @Column(name = "level")
    private Integer level;

    @Column(name = "stats", length = 255)
    private String stats;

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

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getStats() {
        return stats;
    }

    public void setStats(String stats) {
        this.stats = stats;
    }

    public String getStatuses() {
        return statuses;
    }

    public void setStatuses(String statuses) {
        this.statuses = statuses;
    }

    public String getInjuries() {
        return injuries;
    }

    public void setInjuries(String injuries) {
        this.injuries = injuries;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public Integer getHeadcount() {
        return headcount;
    }

    public void setHeadcount(Integer headcount) {
        this.headcount = headcount;
    }

    public Integer getStartHeadcount() {
        return startHeadcount;
    }

    public void setStartHeadcount(Integer startHeadcount) {
        this.startHeadcount = startHeadcount;
    }

    public Long getChiefEnemyId() {
        return chiefEnemyId;
    }

    public void setChiefEnemyId(Long chiefEnemyId) {
        this.chiefEnemyId = chiefEnemyId;
    }

    public String getMoraleState() {
        return moraleState;
    }

    public void setMoraleState(String moraleState) {
        this.moraleState = moraleState;
    }

    public DtCharacter getNpc() {
        return npc;
    }

    public void setNpc(DtCharacter npc) {
        this.npc = npc;
    }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @PreUpdate
    public void preUpdate() {
        this.maintainAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public DtEncounterEnemy() {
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

    public DtMonster getMonster() {
        return monster;
    }

    public void setMonster(DtMonster monster) {
        this.monster = monster;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Integer getHp() {
        return hp;
    }

    public void setHp(Integer hp) {
        this.hp = hp;
    }

    public Integer getMaxHp() {
        return maxHp;
    }

    public void setMaxHp(Integer maxHp) {
        this.maxHp = maxHp;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public DtLocation getCorpseLocation() {
        return corpseLocation;
    }

    public void setCorpseLocation(DtLocation corpseLocation) {
        this.corpseLocation = corpseLocation;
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
