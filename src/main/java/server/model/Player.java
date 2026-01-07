package main.java.server.model;

import java.io.*;
import java.net.Socket;
import java.util.*;

public class Player {
    private String id;
    private String name;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private List<Card> hand = new ArrayList<>();
    private boolean ready = false;
    private int userId = -1;
    private Room currentRoom = null;

    public Player(Socket socket, BufferedReader in, PrintWriter out) {
        this.id = UUID.randomUUID().toString();
        this.socket = socket;
        this.in = in;
        this.out = out;
    }

    // getters / setters
    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public PrintWriter getOut() { return out; }
    public List<Card> getHand() { return hand; }
    public boolean isReady() { return ready; }
    public void setReady(boolean ready) { this.ready = ready; }
    public int getUserId() {return userId;}
    public void setUserId(int userId) {this.userId = userId;}
    public Room getCurrentRoom() {return currentRoom;}
    public void setCurrentRoom(Room room) {this.currentRoom = room;}

    // Thêm method này vào class Player
    public List<String> getHandAsStringList() {
        List<String> result = new ArrayList<>();
        for (Card card : hand) {
            result.add(card.getCode());
        }
        return result;
    }
}

