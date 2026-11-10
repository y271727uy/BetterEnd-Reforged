package org.betterx.bclib.worlds.together.world.event;

public interface Event<T> {
    boolean on(T handler);
}
