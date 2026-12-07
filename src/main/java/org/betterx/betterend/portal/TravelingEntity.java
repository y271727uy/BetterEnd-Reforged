package org.betterx.betterend.portal;

import org.jetbrains.annotations.Nullable;

/**
 * Manages state for entities traveling through end portals.
 * The state is created lazily on first portal contact, so ordinary entities carry no extra allocation.
 */
public interface TravelingEntity {
    @Nullable TravelerState be_getTravelerState();

    TravelerState be_getOrCreateTravelerState();
}
