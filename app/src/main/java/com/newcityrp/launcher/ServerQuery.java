package com.newcityrp.launcher;

import android.content.Context;

import com.joom.paranoid.Obfuscate;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import java.util.StringTokenizer;

@Obfuscate
public final class ServerQuery {
    private DatagramSocket socket = null;
    private InetAddress serverAddress = null;
    private String serverIp = "";
    private String serverHostAddress = "";
    private int port = 0;
    private final Random random = new Random();
    private boolean isInitialized = false;

    // lock to protect socket send/receive/close
    private final Object socketLock = new Object();

    private final LogManager logManager;

    public ServerQuery(String ip, int port, Context context) {
        this.logManager = new LogManager(context);

        try {
            this.serverIp = ip;
            this.serverAddress = InetAddress.getByName(ip);
            this.serverHostAddress = this.serverAddress.getHostAddress();
        } catch (UnknownHostException e) {
            logManager.logDebug("ServerQuery: Initialization failed - unknown host", e.toString());
            this.serverAddress = null;
        }

        try {
            this.socket = new DatagramSocket();
            this.socket.setSoTimeout(2000); // 2s timeout
        } catch (SocketException e) {
            logManager.logDebug("ServerQuery: Socket creation failed", e.toString());
            this.socket = null;
        }

        this.port = port;
        this.isInitialized = (this.serverAddress != null && this.socket != null);
        if (!this.isInitialized) {
            logManager.logDebug("ServerQuery: Not initialized properly", "serverAddress:" + (serverAddress != null) + " socket:" + (socket != null));
        }
    }

    private DatagramPacket createPacket(String command) {
        if (!isInitialized) {
            logManager.logDebug("ServerQuery: createPacket failed - not initialized", command);
            return null;
        }
        if (serverHostAddress == null || serverHostAddress.isEmpty()) {
            logManager.logDebug("ServerQuery: createPacket failed - serverHostAddress empty", command);
            return null;
        }

        try {
            StringTokenizer tokenizer = new StringTokenizer(serverHostAddress, ".");
            if (tokenizer.countTokens() < 4) {
                logManager.logDebug("ServerQuery: createPacket failed - invalid IP tokens", serverHostAddress);
                return null;
            }

            byte[] commandBytes = command.getBytes(StandardCharsets.US_ASCII);
            byte[] data = new byte[10 + commandBytes.length];

            // SAMP prefix
            data[0] = 'S'; data[1] = 'A'; data[2] = 'M'; data[3] = 'P';

            // IP bytes
            data[4] = (byte) Integer.parseInt(tokenizer.nextToken());
            data[5] = (byte) Integer.parseInt(tokenizer.nextToken());
            data[6] = (byte) Integer.parseInt(tokenizer.nextToken());
            data[7] = (byte) Integer.parseInt(tokenizer.nextToken());

            // port - low byte first (original code used this)
            data[8] = (byte) (port & 0xFF);
            data[9] = (byte) ((port >> 8) & 0xFF);

            System.arraycopy(commandBytes, 0, data, 10, commandBytes.length);

            return new DatagramPacket(data, data.length, serverAddress, port);
        } catch (Exception e) {
            logManager.logDebug("ServerQuery: Packet creation failed", e.toString());
            return null;
        }
    }

    /**
     * Returns exact-length byte[] or null on error/timeout
     */
    private byte[] receiveData() {
        if (!isInitialized) {
            logManager.logDebug("ServerQuery", "receiveData: not initialized");
            return null;
        }

        byte[] buffer = new byte[4096];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

        synchronized (socketLock) {
            if (socket == null || socket.isClosed()) {
                logManager.logDebug("ServerQuery", "receiveData: socket null or closed");
                return null;
            }
            try {
                socket.receive(packet); // may throw SocketTimeoutException
                int len = packet.getLength();
                byte[] actual = Arrays.copyOf(packet.getData(), len);
                // log ASCII-trimmed string safely (avoid binary noise)
                try {
                    String ascii = new String(actual, StandardCharsets.US_ASCII).trim();
                    logManager.logDebug("ServerQuery: Data received", ascii);
                } catch (Exception ex) {
                    // ignore formatting errors in logging
                    logManager.logDebug("ServerQuery: Data received (raw bytes)", "len=" + len);
                }
                return actual;
            } catch (IOException e) {
                logManager.logDebug("ServerQuery: Data reception failed", e.toString());
                return null;
            }
        }
    }

    /**
     * Returns ASCII-string response or null on error/timeout
     */
    private String receiveResponse() {
        byte[] data = receiveData();
        if (data == null) return null;

        try {
            String response = new String(data, StandardCharsets.US_ASCII).trim();
            logManager.logDebug("ServerQuery: Received response", response);
            return response;
        } catch (Exception e) {
            logManager.logDebug("ServerQuery: receiveResponse decode failed", e.toString());
            return null;
        }
    }

    private void sendPacket(DatagramPacket packet) {
        if (packet == null) {
            logManager.logDebug("ServerQuery", "sendPacket: packet is null, skipping");
            return;
        }

        synchronized (socketLock) {
            if (socket == null || socket.isClosed()) {
                logManager.logDebug("ServerQuery", "sendPacket: socket is null or closed, skipping send");
                return;
            }
            try {
                socket.send(packet);
                // logging trimmed to avoid binary noise
                try {
                    String snippet = new String(packet.getData(), 0, Math.min(packet.getLength(), 128), StandardCharsets.US_ASCII);
                    logManager.logDebug("ServerQuery: Packet sent", snippet);
                } catch (Exception ex) {
                    logManager.logDebug("ServerQuery: Packet sent (bytes)", "len=" + packet.getLength());
                }
            } catch (IOException e) {
                logManager.logDebug("ServerQuery: Packet sending failed", e.toString());
            } catch (Exception e) {
                // defensive catch for any unexpected errors from underlying impl
                logManager.logDebug("ServerQuery: Unexpected error while sending", e.toString());
            }
        }
    }

    public void closeSocket() {
        synchronized (socketLock) {
            if (socket != null && !socket.isClosed()) {
                socket.close();
                logManager.logDebug("ServerQuery", "Socket closed.");
            }
            socket = null;
            isInitialized = false;
        }
    }

    public boolean pingServer() {
        if (!isInitialized) {
            logManager.logDebug("ServerQuery", "pingServer: not initialized");
            return false;
        }

        int uniqueId = random.nextInt(8999) + 1000;
        String command = "p" + uniqueId;
        DatagramPacket packet = createPacket(command);
        sendPacket(packet);

        try {
            String response = receiveResponse();
            if (response == null) {
                logManager.logDebug("ServerQuery: Ping response null (timeout?)", command);
                return false;
            }

            // Clean the response to remove non-ASCII characters
            String cleanResponse = response.replaceAll("[^\\x00-\\x7F]", "");

            boolean success = cleanResponse.contains(command);
            logManager.logDebug("ServerQuery: Ping success", String.valueOf(success), "response: ", cleanResponse, "cmd: ", command);
            return success;
        } catch (Exception e) {
            logManager.logDebug("ServerQuery: Ping failed", e.toString());
            return false;
        }
    }

    /**
     * Returns string array or null if failed to fetch info
     */
    public String[] getServerInfo() {
        if (!isInitialized) {
            logManager.logDebug("ServerQuery", "getServerInfo: not initialized");
            return null;
        }

        sendPacket(createPacket("i"));
        byte[] data = receiveData();
        if (data == null || data.length < 12) {
            logManager.logDebug("ServerQuery", "getServerInfo: receiveData returned null or too short");
            return null;
        }

        try {
            ByteBuffer buffer = ByteBuffer.wrap(data);
            buffer.order(ByteOrder.LITTLE_ENDIAN);

            // adjust position based on protocol: your original used position(11)
            // but make sure buffer length is enough
            if (buffer.capacity() <= 11) {
                logManager.logDebug("ServerQuery", "getServerInfo: packet too short for header");
                return null;
            }
            buffer.position(11);

            String[] serverInfo = new String[6];
            serverInfo[0] = Byte.toString(buffer.get()); // locked
            serverInfo[1] = Short.toString(buffer.getShort()); // players online
            serverInfo[2] = Short.toString(buffer.getShort()); // max players

            // safe read string with length checks
            int nameLength = buffer.getInt();
            if (nameLength < 0 || nameLength > buffer.remaining()) {
                logManager.logDebug("ServerQuery", "getServerInfo: invalid nameLength=" + nameLength);
                return null;
            }
            byte[] nameBytes = new byte[nameLength];
            buffer.get(nameBytes);
            serverInfo[3] = new String(nameBytes, Charset.forName("windows-1251"));

            int modeLength = buffer.getInt();
            if (modeLength < 0 || modeLength > buffer.remaining()) {
                logManager.logDebug("ServerQuery", "getServerInfo: invalid modeLength=" + modeLength);
                return null;
            }
            byte[] modeBytes = new byte[modeLength];
            buffer.get(modeBytes);
            serverInfo[4] = new String(modeBytes, StandardCharsets.US_ASCII);

            int mapLength = buffer.getInt();
            if (mapLength < 0 || mapLength > buffer.remaining()) {
                logManager.logDebug("ServerQuery", "getServerInfo: invalid mapLength=" + mapLength);
                return null;
            }
            byte[] mapBytes = new byte[mapLength];
            buffer.get(mapBytes);
            serverInfo[5] = new String(mapBytes, StandardCharsets.US_ASCII);

            logManager.logDebug("ServerQuery: Server info retrieved", String.join(", ", serverInfo));
            return serverInfo;
        } catch (Exception e) {
            logManager.logDebug("ServerQuery: Unexpected parse error", e.toString());
            return null;
        }
    }

    public long getPingTime() {
        if (!isInitialized) {
            logManager.logDebug("ServerQuery", "getPingTime: not initialized");
            return -1;
        }

        int uniqueId = random.nextInt(8999) + 1000;
        String command = "p" + uniqueId;
        DatagramPacket packet = createPacket(command);
        long startTime = System.currentTimeMillis();
        sendPacket(packet);
        byte[] resp = receiveData();
        if (resp == null) {
            logManager.logDebug("ServerQuery", "getPingTime: no response (timeout?)");
            return -1;
        }
        long pingTime = System.currentTimeMillis() - startTime;
        logManager.logDebug("ServerQuery: Ping time", String.valueOf(pingTime));
        return pingTime;
    }
}
