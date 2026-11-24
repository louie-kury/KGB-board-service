package com.louiekury.board.board.domain;

import java.util.UUID;

public final class Board {
    private final UUID uuid;
    private final String name;

    public Board(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }
}
