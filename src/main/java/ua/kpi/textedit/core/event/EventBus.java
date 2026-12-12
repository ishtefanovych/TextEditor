package ua.kpi.textedit.core.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class EventBus {

    private final Map<Class<? extends Event>, List<IObserver<? extends Event>>> observers = new ConcurrentHashMap<>();

    public <E extends Event> void subscribe(Class<E> type, IObserver<E> observer) {
        observers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(observer);
    }

    public <E extends Event> void unsubscribe(Class<E> type, IObserver<E> observer) {
        List<IObserver<? extends Event>> list = observers.get(type);
        if (list != null) {
            list.remove(observer);
        }
    }

    @SuppressWarnings("unchecked")
    public <E extends Event> void publish(E event) {
        List<IObserver<? extends Event>> list = observers.get(event.getClass());
        if (list == null) {
            return;
        }
        for (IObserver<? extends Event> observer : list) {
            ((IObserver<E>) observer).onEvent(event);
        }
    }
}
