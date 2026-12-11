package in.fixna.platform.hospitality.observability;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Drives readiness: flips true only after the Spring context is fully
 * refreshed (ApplicationReadyEvent), so load balancers never route to a
 * half-started application. In the consolidated app this is consumed by the
 * platform health surface rather than a product-local controller.
 */
@Component
public class AppReadiness implements BooleanSupplier {

    private final AtomicBoolean ready = new AtomicBoolean(false);

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        ready.set(true);
    }

    @Override
    public boolean getAsBoolean() {
        return ready.get();
    }
}