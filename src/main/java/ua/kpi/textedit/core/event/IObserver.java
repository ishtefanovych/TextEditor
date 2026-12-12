package ua.kpi.textedit.core.event;

@FunctionalInterface
public interface IObserver<E extends Event> {

    void onEvent(E event);
}
