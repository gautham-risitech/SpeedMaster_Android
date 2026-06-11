package com.speedmaster.service;

import android.content.Context;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import com.hoho.android.usbserial.driver.UsbSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialPort;
import com.hoho.android.usbserial.driver.UsbSerialProber;
import com.hoho.android.usbserial.util.SerialInputOutputManager;
import org.json.JSONObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// ─────────────────────────────────────────────────────────────────────────────
// UsbSerialManager  —  Hub ↔ Tablet communication
//
// Singleton. Obtain via UsbSerialManager.getInstance(context).
//
// Usage:
//   UsbSerialManager hub = UsbSerialManager.getInstance(context);
//   hub.addListener(listener);
//   hub.connect();
//   hub.sendActivate("R2", drillId, seqNo);
//
// All received messages are delivered to registered HubMessageListener
// callbacks on the calling thread (use Handler to post to UI thread).
// ─────────────────────────────────────────────────────────────────────────────
public class UsbSerialManager {

    // ── Listener interface ────────────────────────────────────────────────────
    public interface HubMessageListener {
        void onMessage(HubMessage message);
        void onConnectionChanged(boolean connected);
    }

    // ── State ─────────────────────────────────────────────────────────────────
    private UsbSerialPort           port;
    private SerialInputOutputManager ioManager;
    private final ExecutorService   executor = Executors.newSingleThreadExecutor();
    private final StringBuilder     readBuffer = new StringBuilder();
    private final List<HubMessageListener> listeners = new ArrayList<>();
    private boolean connected = false;

    // ── Singleton ─────────────────────────────────────────────────────────────
    private static volatile UsbSerialManager INSTANCE;
    private final Context appContext;

    private UsbSerialManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public static UsbSerialManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (UsbSerialManager.class) {
                if (INSTANCE == null) INSTANCE = new UsbSerialManager(context);
            }
        }
        return INSTANCE;
    }

    // ── Listener management ───────────────────────────────────────────────────

    public void addListener(HubMessageListener l)    { listeners.add(l); }
    public void removeListener(HubMessageListener l) { listeners.remove(l); }

    private void notifyMessage(HubMessage msg) {
        for (HubMessageListener l : new ArrayList<>(listeners)) l.onMessage(msg);
    }

    private void notifyConnection(boolean state) {
        connected = state;
        for (HubMessageListener l : new ArrayList<>(listeners)) l.onConnectionChanged(state);
    }

    // ── Connection ────────────────────────────────────────────────────────────

    public boolean connect() {
        if (port != null) return true;

        UsbManager usbManager = (UsbManager) appContext.getSystemService(Context.USB_SERVICE);
        List<UsbSerialDriver> drivers =
                UsbSerialProber.getDefaultProber().findAllDrivers(usbManager);

        if (drivers.isEmpty()) {
            notifyConnection(false);
            return false;
        }

        UsbSerialDriver driver = drivers.get(0);
        UsbDeviceConnection connection = usbManager.openDevice(driver.getDevice());
        if (connection == null) {
            // Permission not yet granted — caller must request via
            // UsbManager.requestPermission() and retry connect()
            notifyConnection(false);
            return false;
        }

        try {
            port = driver.getPorts().get(0);
            port.open(connection);
            port.setParameters(115200, 8,
                    UsbSerialPort.STOPBITS_1,
                    UsbSerialPort.PARITY_NONE);
        } catch (IOException e) {
            notifyConnection(false);
            return false;
        }

        ioManager = new SerialInputOutputManager(port,
                new SerialInputOutputManager.Listener() {
                    @Override public void onNewData(byte[] data) { onBytesReceived(data); }
                    @Override public void onRunError(Exception e) { disconnect(); }
                });
        executor.submit(ioManager);
        notifyConnection(true);
        return true;
    }

    public void disconnect() {
        if (ioManager != null) { ioManager.stop(); ioManager = null; }
        if (port != null) {
            try { port.close(); } catch (IOException ignored) {}
            port = null;
        }
        notifyConnection(false);
    }

    public boolean isConnected() { return connected; }

    // ── Receive ───────────────────────────────────────────────────────────────

    private void onBytesReceived(byte[] data) {
        readBuffer.append(new String(data, StandardCharsets.UTF_8));
        int idx;
        while ((idx = readBuffer.indexOf("\n")) >= 0) {
            String line = readBuffer.substring(0, idx).trim();
            readBuffer.delete(0, idx + 1);
            if (!line.isEmpty()) parseLine(line);
        }
    }

    private void parseLine(String line) {
        try {
            JSONObject json = new JSONObject(line);
            String msgType  = json.optString("msg_type", "");
            HubMessage msg;

            switch (msgType) {
                case "HUB_READY":
                    msg = new HubMessage.HubReady();
                    break;
                case "EVT_ACK_ON":
                    msg = new HubMessage.EvtAckOn(
                            json.getString("corner_id"),
                            json.getLong("drill_id"),
                            json.getInt("seq_no"),
                            json.getLong("t_led_on_ms"));
                    break;
                case "EVT_HIT":
                    msg = new HubMessage.EvtHit(
                            json.getString("corner_id"),
                            json.getLong("drill_id"),
                            json.getInt("seq_no"),
                            json.getLong("reaction_time_ms"),
                            json.getLong("t_led_on_ms"),
                            json.getLong("t_press_ms"));
                    break;
                case "EVT_TIMEOUT":
                    msg = new HubMessage.EvtTimeout(
                            json.getString("corner_id"),
                            json.getLong("drill_id"),
                            json.getInt("seq_no"));
                    break;
                case "EVT_STATUS":
                    msg = new HubMessage.EvtStatus(
                            json.getString("corner_id"),
                            json.getInt("battery_pct"),
                            json.getInt("rssi_dbm"),
                            json.optInt("fw_major", 1),
                            json.optInt("fw_minor", 0));
                    break;
                case "EVT_HEARTBEAT":
                    msg = new HubMessage.EvtHeartbeat(
                            json.getString("corner_id"),
                            json.getInt("battery_pct"),
                            json.getLong("uptime_ms"));
                    break;
                case "EVT_CIU_OFFLINE":
                    msg = new HubMessage.EvtCiuOffline(json.getString("corner_id"));
                    break;
                case "EVT_CIU_ONLINE":
                    msg = new HubMessage.EvtCiuOnline(json.getString("corner_id"));
                    break;
                case "EVT_CIU_UNREACHABLE":
                    msg = new HubMessage.EvtCiuUnreachable(
                            json.getString("corner_id"),
                            json.getInt("seq_no"),
                            json.getLong("drill_id"));
                    break;
                case "EVT_DRILL_ENDED":
                    msg = new HubMessage.EvtDrillEnded(json.getLong("drill_id"));
                    break;
                default:
                    msg = new HubMessage.ParseError(line);
                    break;
            }
            notifyMessage(msg);
        } catch (Exception e) {
            notifyMessage(new HubMessage.ParseError(line));
        }
    }

    // ── Send ──────────────────────────────────────────────────────────────────

    private void sendJson(JSONObject json) {
        if (port == null) return;
        try {
            byte[] bytes = (json.toString() + "\n").getBytes(StandardCharsets.UTF_8);
            port.write(bytes, 200);
        } catch (IOException ignored) {}
    }

    public void sendActivate(String cornerId, long drillId, int seqNo) {
        try {
            JSONObject j = new JSONObject();
            j.put("msg_type",  "CMD_ACTIVATE");
            j.put("corner_id", cornerId);
            j.put("drill_id",  drillId);
            j.put("seq_no",    seqNo);
            sendJson(j);
        } catch (Exception ignored) {}
    }

    public void sendDrillEnd(long drillId) {
        try {
            JSONObject j = new JSONObject();
            j.put("msg_type", "CMD_DRILL_END");
            j.put("drill_id", drillId);
            sendJson(j);
        } catch (Exception ignored) {}
    }

    public void sendWake(long drillId) {
        try {
            JSONObject j = new JSONObject();
            j.put("msg_type", "CMD_WAKE");
            j.put("drill_id", drillId);
            sendJson(j);
        } catch (Exception ignored) {}
    }

    public void sendStatusReqAll() {
        try {
            JSONObject j = new JSONObject();
            j.put("msg_type",  "CMD_STATUS_REQ");
            j.put("corner_id", "ALL");
            sendJson(j);
        } catch (Exception ignored) {}
    }

    public void sendStatusReq(String cornerId) {
        try {
            JSONObject j = new JSONObject();
            j.put("msg_type",  "CMD_STATUS_REQ");
            j.put("corner_id", cornerId);
            sendJson(j);
        } catch (Exception ignored) {}
    }
}