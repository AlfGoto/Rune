package com.alfgoto.rune.gameplay.fishing;

import java.util.UUID;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;

/** A mocked hook with its two countdowns, which MockBukkit does not have (it would skip the test). */
final class CountingHook extends FishHookMock {

    private int wait;
    private int swim;

    CountingHook(ServerMock server) {
        super(server, UUID.randomUUID());
    }

    @Override
    public int getWaitTime() {
        return wait;
    }

    @Override
    public void setWaitTime(int ticks) {
        wait = ticks;
    }

    @Override
    public int getTimeUntilBite() {
        return swim;
    }

    @Override
    public void setTimeUntilBite(int ticks) {
        swim = ticks;
    }
}
