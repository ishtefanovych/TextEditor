package ua.kpi.textedit.editing;

public interface ICommand {

    void execute();

    void undo();

    String name();

    default boolean mergeWith(ICommand next) {
        return false;
    }
}
