package ru.otus.java.pro.homeworks.homework18.datastore;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class RoomPolicy {
    static final String OBSERVER_ROOM = "1408";

    private RoomPolicy() {}

    static void requireValidRoom(String roomId) {
        if (roomId == null || !roomId.matches("[1-9][0-9]{0,18}")) {
            throw invalidRoom();
        }

        try {
            Long.parseLong(roomId);
        } catch (NumberFormatException exception) {
            throw invalidRoom();
        }
    }

    static void requireWritableRoom(String roomId) {
        requireValidRoom(roomId);

        if (OBSERVER_ROOM.equals(roomId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Комната 1408 доступна только для чтения");
        }
    }

    private static ResponseStatusException invalidRoom() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Номер комнаты должен быть положительным целым числом без ведущих нулей");
    }
}