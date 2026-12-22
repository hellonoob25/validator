package dev.imsb.sb;

import dev.imsb.sb.net.SignatureServer;
import dev.imsb.sb.net.TicketServer;
import net.fabricmc.api.ModInitializer;

/**
 * sb entrypoint. Brings up the local runtime services used during game startup.
 */
public final class SbMod implements ModInitializer {
    @Override
    public void onInitialize() {
        SignatureServer.start();
        TicketServer.start();
    }
}
