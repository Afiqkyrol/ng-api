package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.LedgerEntryDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.StatChangeDto;
import com.cerouno.mythrift.games.ng.entity.DtStatLog;

import java.util.List;

/**
 * Turns the stat log into what the player reads. Older entries hold raw source codes, so the wording is settled here.
 */
public final class StatChangeHelper {

    private static final String UNSPENT_POINTS = "unspent_points";

    private StatChangeHelper() {
    }

    public static List<StatChangeDto> changes(List<DtStatLog> logs) {
        return logs.stream().filter(l -> !UNSPENT_POINTS.equals(l.getFieldName()))
                .map(l -> new StatChangeDto(l.getFieldName(), l.getDelta(), reason(l.getReason()))).toList();
    }

    public static LedgerEntryDto ledgerEntry(DtStatLog log) {
        return new LedgerEntryDto(log.getTurnNumber(), log.getFieldName(), log.getDelta(), reason(log.getReason()), log.getGameDay());
    }

    static String reason(String raw) {
        if (raw == null || raw.isBlank()) return "Unknown";
        return switch (raw.trim().toLowerCase()) {
            case "loot" -> "Loot found";
            case "quest" -> "Quest reward";
            case "wage" -> "Wages";
            case "discovery" -> "Made a discovery";
            case "milestone" -> "Story milestone";
            case "training" -> "Training";
            case "flee" -> "Ran from a fight";
            default -> Character.toUpperCase(raw.trim().charAt(0)) + raw.trim().substring(1);
        };
    }
}
