package ua.kpi.textedit.macro;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.storage.StorageException;
import ua.kpi.textedit.storage.StorageService;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MacroService implements IService {

    public static final String NAME = "macro";
    public static final int MAX_TIMES = 1000;

    private final EditService edits;
    private final EventBus bus;
    private final MacroRepository repository;
    private final List<MacroStep> recorded = new ArrayList<>();
    private boolean recording;
    private Macro last;

    public MacroService(StorageService storage, EditService edits, EventBus bus) {
        this.edits = edits;
        this.bus = bus;
        this.repository = new MacroRepository(storage);
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
        recording = false;
        recorded.clear();
    }

    public void startRecording() {
        recorded.clear();
        recording = true;
        bus.publish(new MacroEvents.RecordingChanged(true));
    }

    public Macro stopRecording() {
        recording = false;
        bus.publish(new MacroEvents.RecordingChanged(false));
        if (recorded.isEmpty()) {
            return null;
        }
        last = new Macro(0, "Останній запис", recorded);
        return last;
    }

    public boolean isRecording() {
        return recording;
    }

    public void record(MacroStep step) {
        if (!recording) {
            return;
        }
        if (!recorded.isEmpty()) {
            int lastIndex = recorded.size() - 1;
            MacroStep previous = recorded.get(lastIndex);
            if (previous.action() == step.action()) {
                if (step.action() == MacroAction.INSERT_TEXT) {
                    recorded.set(lastIndex, MacroStep.text(previous.param() + step.param()));
                    return;
                }
                if (step.action().isCountable()) {
                    recorded.set(lastIndex, MacroStep.of(step.action(), previous.count() + step.count()));
                    return;
                }
            }
        }
        recorded.add(step);
    }

    public List<MacroStep> recordedSteps() {
        return List.copyOf(recorded);
    }

    public MacroCommand play(Document document, int caret, Macro macro, int times) {
        if (times < 1 || times > MAX_TIMES) {
            throw new IllegalArgumentException("Кількість повторів має бути від 1 до " + MAX_TIMES);
        }
        MacroCommand command = new MacroCommand(edits.buffer(document), caret, macro, times);
        command.execute();
        if (command.changedText()) {
            edits.history(document).record(command);
        }
        return command;
    }

    public Macro last() {
        return last;
    }

    public void setLast(Macro macro) {
        last = macro;
    }

    public Macro save(String name, List<MacroStep> steps) {
        try {
            Macro macro = repository.save(name.trim(), steps);
            last = macro;
            bus.publish(new MacroEvents.MacrosChanged());
            return macro;
        } catch (SQLException e) {
            throw new StorageException("Не вдалося зберегти макрос", e);
        }
    }

    public boolean exists(String name) {
        try {
            return repository.exists(name.trim());
        } catch (SQLException e) {
            throw new StorageException("Не вдалося перевірити назву макросу", e);
        }
    }

    public List<Macro> list() {
        try {
            return repository.findAll();
        } catch (SQLException e) {
            throw new StorageException("Не вдалося завантажити макроси", e);
        }
    }

    public void delete(Macro macro) {
        try {
            repository.delete(macro.id());
            if (last != null && last.id() == macro.id()) {
                last = null;
            }
            bus.publish(new MacroEvents.MacrosChanged());
        } catch (SQLException e) {
            throw new StorageException("Не вдалося видалити макрос", e);
        }
    }
}
