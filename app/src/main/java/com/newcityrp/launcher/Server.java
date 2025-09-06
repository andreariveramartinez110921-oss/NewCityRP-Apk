package com.newcityrp.launcher;

import com.joom.paranoid.Obfuscate;

import java.util.Objects;

@Obfuscate
public class Server {
    private String name;
    private String ip;
    private int port;
    private boolean hasPassword;
    private int onlinePlayers;
    private int maxPlayers;
    private String logoUrl;
    private int ping;

    public Server(String name, String ip, int port, boolean hasPassword, int onlinePlayers, int maxPlayers) {
        this.name = name;
        this.ip = ip;
        this.port = port;
        this.hasPassword = hasPassword;
        this.onlinePlayers = onlinePlayers;
        this.maxPlayers = maxPlayers;
    }

    // Getters
    public String getName() { return name; }
    public String getIp() { return ip; }
    public int getPort() { return port; }
    public boolean hasPassword() { return hasPassword; }
    public int getOnlinePlayers() { return onlinePlayers; }
    public int getMaxPlayers() { return maxPlayers; }

    // Setters
    public void setName(String name) {this.name = name.trim();}
    public void setHasPassword(boolean password) {this.hasPassword = password;}
    public void setOnlinePlayers(int onlineplayer) {this.onlinePlayers = onlineplayer;}
    public void setMaxPlayers(int maxplayer) {this.maxPlayers = maxplayer;}

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public int getPing() { return ping; }
    public void setPing(int ping) { this.ping = ping; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Server server = (Server) o;
        return getPort() == server.getPort() && getIp().equals(server.getIp());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getIp(), getPort());
    }
}