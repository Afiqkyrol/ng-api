package com.cerouno.mythrift.games.ng.service.implementation;

/** Package-private texts of StoryServiceImpl, for tests in other packages. */
public final class StoryServiceTestAccess {
    private StoryServiceTestAccess() {
    }

    public static String firstReplyAiOnly() {
        return StoryServiceImpl.FIRST_REPLY_AI_ONLY;
    }

    public static String ownTimeAiOnly() {
        return StoryServiceImpl.OWN_TIME_AI_ONLY;
    }
}
