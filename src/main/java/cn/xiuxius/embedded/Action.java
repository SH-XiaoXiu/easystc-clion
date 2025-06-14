package cn.xiuxius.embedded;


import java.util.Arrays;

public enum Action {
    RUN("Run", "build"),
    BUILD("Build", "build"),
    FLUSH("Flush", "build -f"),
    CLEAN("Clean", "build -c");

    private final String name;
    private final String command;

    Action(String name, String command) {
        this.name = name;
        this.command = command;
    }

    public String getName() {
        return name;
    }

    public static String[] nameValues() {
        return Arrays.stream(values()).map(Action::getName).toArray(String[]::new);
    }

    public static Action fromName(String name) {
        for (Action action : values()) {
            if (action.name.equals(name)) {
                return action;
            }
        }
        return null;
    }

    public String getCommand() {
        return command;
    }
}
