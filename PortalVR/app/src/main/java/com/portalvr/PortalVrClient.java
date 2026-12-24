package com.portalvr;

import java.net.URI;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

public final class PortalVrClient extends WebSocketClient {
    public interface MessageHandler { void onMessage(String message); }
    public interface StatusHandler { void onStatus(String status); }
    private final MessageHandler messages;
    private final StatusHandler statuses;

    public PortalVrClient(String url, MessageHandler messages, StatusHandler statuses) throws Exception {
        super(new URI(url));
        this.messages = messages;
        this.statuses = statuses;
        setConnectionLostTimeout(5);
    }
    @Override public void onOpen(ServerHandshake handshake) { statuses.onStatus("Connected to PortalVR PC bridge."); }
    @Override public void onMessage(String message) { messages.onMessage(message); }
    @Override public void onClose(int code, String reason, boolean remote) { statuses.onStatus("Bridge disconnected: " + reason); }
    @Override public void onError(Exception ex) { statuses.onStatus("WebSocket error: " + ex.getMessage()); }
}
