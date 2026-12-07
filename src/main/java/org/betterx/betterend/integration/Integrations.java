package org.betterx.betterend.integration;

import org.betterx.bclib.api.v2.ModIntegrationAPI;
import org.betterx.bclib.integration.ModIntegration;
import org.betterx.betterend.integration.elytraslot.ElytraSlotCompat;

public class Integrations {
    public static final ModIntegration NOURISH = ModIntegrationAPI.register(new NourishIntegration());

    public static void init() {
        ElytraSlotCompat.init();
    }
}
