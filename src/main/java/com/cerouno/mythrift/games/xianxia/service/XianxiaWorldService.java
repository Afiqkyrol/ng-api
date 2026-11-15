package com.cerouno.mythrift.games.xianxia.service;

import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.ActionRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.ActionResult;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.CreateWorldRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.MapView;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.SceneView;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.StartLifeRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.WorldSummary;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.WorldView;

import java.util.List;

/** Worlds, lives and the actions of a life (docs/games/xianxia/api.md). Every call is for one user's own worlds. */
public interface XianxiaWorldService {

    List<WorldSummary> list(Long userId);

    /** Makes a world and rolls its first life's starting options. At most 3 worlds per user. */
    WorldView create(Long userId, CreateWorldRequest request);

    WorldView get(Long userId, Long worldId);

    void delete(Long userId, Long worldId);

    /** Picks a pending starting option and begins the life. */
    WorldView startLife(Long userId, StartLifeRequest request);

    /** Takes one action in the current life. */
    ActionResult act(Long userId, ActionRequest request);

    /** The named NPCs this world's lives have met, newest first. */
    List<com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.NpcView> people(Long userId, Long worldId);

    /**
     * Has the narrator write a scene the engine already decided, and keeps it. If the model fails, the plain text stays
     * and the scene can be asked for again.
     */
    com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.SceneView narrate(Long userId,
            com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.NarrateRequest request);

    /** What the narrator has cost this world. */
    com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.UsageView usage(Long userId, Long worldId);

    /** An art as a manual shows it: what it does, its techniques by level and its paths, for the current character. */
    com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.ArtPreview art(Long userId, Long worldId, String artId);

    /** The regions and roads of the map (12-world-map.md). The same for every world for now. */
    MapView map(Long userId, Long worldId);

    /** A page of the current life's scenes, newest first. */
    List<SceneView> scenes(Long userId, Long worldId, int page);
}
