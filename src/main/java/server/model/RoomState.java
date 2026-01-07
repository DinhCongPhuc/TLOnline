package main.java.server.model;

public enum RoomState {
    WAITING,    // Đang chờ người vào
    READY,      // Đủ 4 người, chờ chủ phòng bấm Start
    PLAYING,    // Đang chơi
    FINISHED
}
