package com.thirdwick.hypixelrejoin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Locale;

public class RejoinTracker {
    public static final RejoinTracker INSTANCE = new RejoinTracker();

    private static final long LOCRAW_TIMEOUT_MS = 30000L;
    private static final long CONFIRM_TIMEOUT_MS = 10000L;
    private final Deque<GameSession> history = new ArrayDeque<>();

    private Object observedWorld;
    private String observedServer;
    private long worldJoinedAt;
    private boolean locrawPending;
    private boolean sendingModLocraw;
    private boolean quickRequeueArmed = true;
    private long locrawSentAt;
    private GameSession pendingConfirmation;
    private long confirmationExpiresAt;

    private RejoinTracker() {
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || minecraft.theWorld == null) {
            observedWorld = null;
            observedServer = null;
            locrawPending = false;
            pendingConfirmation = null;
            return;
        }

        String server = getServerAddress(minecraft);
        if (minecraft.theWorld != observedWorld || !sameServer(server, observedServer)) {
            observedWorld = minecraft.theWorld;
            observedServer = server;
            worldJoinedAt = System.currentTimeMillis();
            locrawPending = false;
            pendingConfirmation = null;

            if (isEnabled() && isHypixel(server)) {
                requestLocraw(minecraft);
            }
        }

        long now = System.currentTimeMillis();
        if (locrawPending && now - locrawSentAt > LOCRAW_TIMEOUT_MS) {
            locrawPending = false;
        }
        if (pendingConfirmation != null && now > confirmationExpiresAt) {
            pendingConfirmation = null;
            sendMessage(EnumChatFormatting.YELLOW + "Re-queue confirmation expired.");
        }

        if (minecraft.currentScreen != null) {
            quickRequeueArmed = false;
        } else if (!quickRequeueArmed && HypixelRejoin.config != null
                && !HypixelRejoin.config.quickRequeue.isActive()) {
            quickRequeueArmed = true;
        }
    }

    public void onQuickRequeueKeybind() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.currentScreen != null || !quickRequeueArmed) {
            quickRequeueArmed = false;
            return;
        }

        quickRequeueArmed = false;
        requestRequeue();
    }

    @SubscribeEvent
    public void onChatReceived(ClientChatReceivedEvent event) {
        if (!locrawPending) {
            return;
        }

        JsonObject response = parseLocraw(event.message.getUnformattedText());
        if (response == null) {
            return;
        }

        String gameType = readString(response, "gametype");
        String mode = readString(response, "mode");
        String map = readString(response, "map");
        String lobbyName = readString(response, "lobbyname");
        if (gameType == null) {
            return;
        }

        event.setCanceled(true);
        locrawPending = false;
        addSession(new GameSession(gameType, mode, map, lobbyName, worldJoinedAt));
    }

    public void onOutgoingChatMessage(String message) {
        if (!sendingModLocraw && message.trim().equalsIgnoreCase("/locraw")) {
            locrawPending = false;
        }
    }

    public void requestRequeue() {
        if (!isEnabled()) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || !isHypixel(getServerAddress(minecraft))) {
            return;
        }

        long now = System.currentTimeMillis();
        if (HypixelRejoin.config.confirmBeforeRequeue && pendingConfirmation != null && now <= confirmationExpiresAt) {
            confirmRequeue();
            return;
        }

        pendingConfirmation = null;
        GameSession session = getMostRecentGame();
        if (session == null) {
            sendMessage(EnumChatFormatting.YELLOW + "No recent re-queueable game has been recorded.");
            return;
        }

        if (HypixelRejoin.config.confirmBeforeRequeue) {
            pendingConfirmation = session;
            confirmationExpiresAt = now + CONFIRM_TIMEOUT_MS;
            sendMessage(EnumChatFormatting.YELLOW + "Re-queue " + session.mode + "?" + EnumChatFormatting.GRAY
                    + " Press the keybind again or type /rejoin confirm within 10 seconds.");
        } else {
            queue(session);
        }
    }

    public void confirmRequeue() {
        if (!isEnabled()) {
            return;
        }
        if (pendingConfirmation == null || System.currentTimeMillis() > confirmationExpiresAt) {
            pendingConfirmation = null;
            sendMessage(EnumChatFormatting.YELLOW + "There is no active re-queue confirmation.");
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || !isHypixel(getServerAddress(minecraft))) {
            pendingConfirmation = null;
            return;
        }

        GameSession session = pendingConfirmation;
        pendingConfirmation = null;
        queue(session);
    }

    public void listHistory() {
        if (history.isEmpty()) {
            sendMessage(EnumChatFormatting.YELLOW + "No recent Hypixel worlds have been recorded.");
            return;
        }

        sendMessage(EnumChatFormatting.GOLD + "Recent Hypixel history:");
        long now = System.currentTimeMillis();
        int index = 1;
        Iterator<GameSession> iterator = history.descendingIterator();
        while (iterator.hasNext()) {
            GameSession session = iterator.next();
            String label = session.lobby ? session.lobbyName.isEmpty() ? "Lobby" : "Lobby / " + session.gameType
                    : session.gameType + " / " + session.mode;
            String detail = session.lobby ? session.lobbyName : session.map;
            String suffix = detail.isEmpty() ? "" : " - " + detail;
            sendMessage(EnumChatFormatting.GRAY.toString() + index++ + ". " + label + suffix + " - "
                    + timeAgo(now - session.joinedAt));
        }
    }

    private void requestLocraw(Minecraft minecraft) {
        locrawPending = true;
        locrawSentAt = System.currentTimeMillis();
        sendingModLocraw = true;
        try {
            minecraft.thePlayer.sendChatMessage("/locraw");
        } finally {
            sendingModLocraw = false;
        }
    }

    private void addSession(GameSession session) {
        if (session.lobby) {
            Iterator<GameSession> iterator = history.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().lobby) {
                    iterator.remove();
                }
            }
        }

        history.addLast(session);
        trimHistory();
    }

    private void trimHistory() {
        int limit = Math.max(1, Math.min(20, Math.round(HypixelRejoin.config.historySize)));
        int games = 0;
        for (GameSession session : history) {
            if (!session.lobby) {
                games++;
            }
        }

        while (games > limit) {
            Iterator<GameSession> iterator = history.iterator();
            while (iterator.hasNext()) {
                if (!iterator.next().lobby) {
                    iterator.remove();
                    games--;
                    break;
                }
            }
        }
    }

    private GameSession getMostRecentGame() {
        Iterator<GameSession> iterator = history.descendingIterator();
        while (iterator.hasNext()) {
            GameSession session = iterator.next();
            if (session.canRequeue()) {
                return session;
            }
        }
        return null;
    }

    private void queue(GameSession session) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || !isHypixel(getServerAddress(minecraft))) {
            return;
        }

        minecraft.thePlayer.sendChatMessage("/play " + session.playMode());
        if (HypixelRejoin.config.showQueueMessage) {
            sendMessage(EnumChatFormatting.GREEN + "Re-queueing " + session.mode + "...");
        }
    }

    private static JsonObject parseLocraw(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end < start) {
            return null;
        }

        try {
            JsonElement parsed = new JsonParser().parse(text.substring(start, end + 1));
            if (!parsed.isJsonObject()) {
                return null;
            }
            JsonObject object = parsed.getAsJsonObject();
            if (!object.has("server") || !object.has("gametype")) {
                return null;
            }
            return readString(object, "server") == null || readString(object, "gametype") == null ? null : object;
        } catch (JsonParseException exception) {
            return null;
        }
    }

    private static String readString(JsonObject object, String key) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        return element.getAsString();
    }

    private static String getServerAddress(Minecraft minecraft) {
        if (minecraft.getCurrentServerData() == null) {
            return "";
        }
        return minecraft.getCurrentServerData().serverIP;
    }

    private static boolean sameServer(String first, String second) {
        return first == null ? second == null : first.equalsIgnoreCase(second);
    }

    private static boolean isHypixel(String address) {
        if (address == null) {
            return false;
        }
        String normalized = address.toLowerCase(Locale.ROOT);
        int colon = normalized.lastIndexOf(':');
        if (colon > 0 && normalized.indexOf(':') == colon) {
            normalized = normalized.substring(0, colon);
        }
        return normalized.equals("hypixel.net") || normalized.endsWith(".hypixel.net")
                || normalized.equals("hypixel.io") || normalized.endsWith(".hypixel.io");
    }

    private static boolean isEnabled() {
        return HypixelRejoin.config != null && HypixelRejoin.config.rejoinEnabled;
    }

    private static String timeAgo(long elapsedMillis) {
        long seconds = Math.max(0L, elapsedMillis / 1000L);
        if (seconds < 60L) {
            return seconds + "s ago";
        }
        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return minutes + "m ago";
        }
        long hours = minutes / 60L;
        if (hours < 24L) {
            return hours + "h ago";
        }
        return (hours / 24L) + "d ago";
    }

    private static void sendMessage(String message) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer != null) {
            minecraft.thePlayer.addChatMessage(new ChatComponentText(message));
        }
    }
}
