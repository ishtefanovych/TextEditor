package ua.kpi.textedit.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ServiceRegistry {

    private final Map<String, IService> services = new LinkedHashMap<>();
    private final List<IService> started = new ArrayList<>();

    public void register(IService service) {
        if (services.containsKey(service.name())) {
            throw new IllegalArgumentException("Сервіс вже зареєстровано: " + service.name());
        }
        services.put(service.name(), service);
    }

    public IService get(String name) {
        IService service = services.get(name);
        if (service == null) {
            throw new IllegalStateException("Сервіс не знайдено: " + name);
        }
        return service;
    }

    public <T extends IService> T get(Class<T> type) {
        for (IService service : services.values()) {
            if (type.isInstance(service)) {
                return type.cast(service);
            }
        }
        throw new IllegalStateException("Сервіс не знайдено: " + type.getSimpleName());
    }

    public void startAll() {
        for (IService service : services.values()) {
            try {
                service.start();
                started.add(service);
            } catch (RuntimeException e) {
                stopAll();
                throw e;
            }
        }
    }

    public void stopAll() {
        for (int i = started.size() - 1; i >= 0; i--) {
            try {
                started.get(i).stop();
            } catch (RuntimeException ignored) {
            }
        }
        started.clear();
    }

    public List<String> names() {
        return List.copyOf(services.keySet());
    }
}
