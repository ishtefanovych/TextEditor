package ua.kpi.textedit.editing;

import java.util.ArrayList;
import java.util.List;

public class CompositeCommand implements ICommand {

    private final String name;
    private final List<ICommand> commands;

    public CompositeCommand(String name, List<ICommand> commands) {
        this.name = name;
        this.commands = new ArrayList<>(commands);
    }

    @Override
    public void execute() {
        for (ICommand command : commands) {
            command.execute();
        }
    }

    @Override
    public void undo() {
        for (int i = commands.size() - 1; i >= 0; i--) {
            commands.get(i).undo();
        }
    }

    @Override
    public String name() {
        return name;
    }

    public List<ICommand> commands() {
        return List.copyOf(commands);
    }

    public int size() {
        return commands.size();
    }
}
