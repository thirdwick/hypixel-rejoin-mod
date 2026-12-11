package com.thirdwick.hypixelrejoin;

import java.util.Locale;

public class GameSession {
    public final String gameType;
    public final String mode;
    public final String map;
    public final String lobbyName;
    public final long joinedAt;
    public final boolean lobby;

    public GameSession(String gameType, String mode, String map, String lobbyName, long joinedAt) {
        this.gameType = gameType;
        this.mode = mode == null ? "" : mode;
        this.map = map == null ? "" : map;
        this.lobbyName = lobbyName == null ? "" : lobbyName;
        this.joinedAt = joinedAt;
        this.lobby = isLobbyValue(gameType) || isLobbyValue(mode) || this.mode.isEmpty() || !this.lobbyName.isEmpty();
    }

    public boolean canRequeue() {
        if (lobby || gameType.equalsIgnoreCase("SKYBLOCK") || gameType.equalsIgnoreCase("HOUSING")) {
            return false;
        }
        return mode.matches("[A-Za-z0-9_]+");
    }

    public String playMode() {
        return mode.toLowerCase(Locale.ROOT);
    }

    private static boolean isLobbyValue(String value) {
        return value != null && (value.equalsIgnoreCase("LOBBY") || value.equalsIgnoreCase("LIMBO")
                || value.equalsIgnoreCase("MAIN"));
    }
}
