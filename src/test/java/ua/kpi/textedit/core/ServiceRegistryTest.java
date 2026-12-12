package ua.kpi.textedit.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceRegistryTest {

    private final List<String> log = new ArrayList<>();

    private class FakeService implements IService {
        private final String name;
        private final boolean failOnStart;

        FakeService(String name, boolean failOnStart) {
            this.name = name;
            this.failOnStart = failOnStart;
        }

        public String name() {
            return name;
        }

        public void start() {
            if (failOnStart) {
                throw new IllegalStateException("fail");
            }
            log.add("start " + name);
        }

        public void stop() {
            log.add("stop " + name);
        }
    }

    @Test
    void findsServiceByNameAndType() {
        ServiceRegistry registry = new ServiceRegistry();
        FakeService service = new FakeService("a", false);
        registry.register(service);

        assertSame(service, registry.get("a"));
        assertSame(service, registry.get(FakeService.class));
    }

    @Test
    void rejectsDuplicateNames() {
        ServiceRegistry registry = new ServiceRegistry();
        registry.register(new FakeService("a", false));

        assertThrows(IllegalArgumentException.class, () -> registry.register(new FakeService("a", false)));
    }

    @Test
    void throwsWhenServiceMissing() {
        ServiceRegistry registry = new ServiceRegistry();

        assertThrows(IllegalStateException.class, () -> registry.get("missing"));
    }

    @Test
    void startsInOrderAndStopsInReverse() {
        ServiceRegistry registry = new ServiceRegistry();
        registry.register(new FakeService("a", false));
        registry.register(new FakeService("b", false));

        registry.startAll();
        registry.stopAll();

        assertEquals(List.of("start a", "start b", "stop b", "stop a"), log);
    }

    @Test
    void stopsStartedServicesWhenStartFails() {
        ServiceRegistry registry = new ServiceRegistry();
        registry.register(new FakeService("a", false));
        registry.register(new FakeService("b", true));

        assertThrows(IllegalStateException.class, registry::startAll);
        assertEquals(List.of("start a", "stop a"), log);
    }
}
