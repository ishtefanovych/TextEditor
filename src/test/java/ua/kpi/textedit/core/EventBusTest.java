package ua.kpi.textedit.core;

import org.junit.jupiter.api.Test;
import ua.kpi.textedit.core.event.ErrorOccurred;
import ua.kpi.textedit.core.event.Event;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.core.event.IObserver;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventBusTest {

    record OtherEvent(int value) implements Event {
    }

    @Test
    void deliversEventToAllSubscribers() {
        EventBus bus = new EventBus();
        List<String> received = new ArrayList<>();
        bus.subscribe(ErrorOccurred.class, e -> received.add("first " + e.message()));
        bus.subscribe(ErrorOccurred.class, e -> received.add("second " + e.message()));

        bus.publish(new ErrorOccurred("oops"));

        assertEquals(List.of("first oops", "second oops"), received);
    }

    @Test
    void deliversOnlyMatchingType() {
        EventBus bus = new EventBus();
        List<Event> received = new ArrayList<>();
        bus.subscribe(OtherEvent.class, received::add);

        bus.publish(new ErrorOccurred("oops"));
        bus.publish(new OtherEvent(5));

        assertEquals(List.of(new OtherEvent(5)), received);
    }

    @Test
    void unsubscribedObserverReceivesNothing() {
        EventBus bus = new EventBus();
        List<Event> received = new ArrayList<>();
        IObserver<ErrorOccurred> observer = received::add;
        bus.subscribe(ErrorOccurred.class, observer);

        bus.unsubscribe(ErrorOccurred.class, observer);
        bus.publish(new ErrorOccurred("oops"));

        assertTrue(received.isEmpty());
    }

    @Test
    void publishWithoutSubscribersDoesNothing() {
        EventBus bus = new EventBus();

        assertDoesNotThrow(() -> bus.publish(new ErrorOccurred("oops")));
    }
}
