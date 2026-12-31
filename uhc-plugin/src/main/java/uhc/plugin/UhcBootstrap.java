package uhc.plugin;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

/**
 * Runs before the worlds are created, so that the bundled datapack can change how ores generate.
 */
public final class UhcBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY.newHandler(event -> {
            try {
                final URI pack = Objects.requireNonNull(getClass().getResource("/datapack"), "The bundled datapack is missing.").toURI();
                event.registrar().discoverPack(pack, "uhc");
            } catch (URISyntaxException e) {
                throw new IllegalStateException("The bundled datapack has an invalid location.", e);
            } catch (IOException e) {
                throw new UncheckedIOException("The bundled datapack cannot be read.", e);
            }
        }));
    }
}
