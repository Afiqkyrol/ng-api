package com.cerouno.mythrift.games.ng.dto;

import com.cerouno.mythrift.core.dto.DtUserDto;

import java.time.LocalDateTime;

public class DtTurnDto {

    private Long id;
    private DtGameDto game;
    private Integer turnNumber;
    private String playerInput;
    private String engineResult;
    private String calculation;
    private String narration;
    private String suggestions;
    private String sceneEdits;
    private String rejectedOptions;
    private String highlights;
    private String fightReport;
    private DtUserDto createdBy;
    private LocalDateTime createdAt;
    private DtUserDto maintainBy;
    private LocalDateTime maintainAt;

    public DtTurnDto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DtGameDto getGame() {
        return game;
    }

    public void setGame(DtGameDto game) {
        this.game = game;
    }

    public Integer getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(Integer turnNumber) {
        this.turnNumber = turnNumber;
    }

    public String getPlayerInput() {
        return playerInput;
    }

    public void setPlayerInput(String playerInput) {
        this.playerInput = playerInput;
    }

    public String getEngineResult() {
        return engineResult;
    }

    public void setEngineResult(String engineResult) {
        this.engineResult = engineResult;
    }

    public String getCalculation() {
        return calculation;
    }

    public void setCalculation(String calculation) {
        this.calculation = calculation;
    }

    public String getNarration() {
        return narration;
    }

    public void setNarration(String narration) {
        this.narration = narration;
    }

    public String getHighlights() {
        return highlights;
    }

    public void setHighlights(String highlights) {
        this.highlights = highlights;
    }

    public String getFightReport() {
        return fightReport;
    }

    public void setFightReport(String fightReport) {
        this.fightReport = fightReport;
    }

    public String getRejectedOptions() {
        return rejectedOptions;
    }

    public void setRejectedOptions(String rejectedOptions) {
        this.rejectedOptions = rejectedOptions;
    }

    public String getSceneEdits() {
        return sceneEdits;
    }

    public void setSceneEdits(String sceneEdits) {
        this.sceneEdits = sceneEdits;
    }

    public String getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(String suggestions) {
        this.suggestions = suggestions;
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
