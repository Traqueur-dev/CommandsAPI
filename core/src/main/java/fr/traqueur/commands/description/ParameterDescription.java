package fr.traqueur.commands.description;

import fr.traqueur.commands.command.Parameter;

import java.util.Objects;

/**
 * A parameter as plain data.
 *
 * @param name        the name
 * @param type        the simple name of the class of the value, such as {@code "Integer"}
 * @param optional    whether the sender may leave it out
 * @param greedy      whether it receives the rest of the input
 * @param description the description, empty if there is none
 */
public record ParameterDescription(String name, String type, boolean optional, boolean greedy, String description) {

    /**
     * Creates a description.
     *
     * @param name        the name
     * @param type        the simple name of the class of the value
     * @param optional    whether the sender may leave it out
     * @param greedy      whether it receives the rest of the input
     * @param description the description
     */
    public ParameterDescription {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(description, "description");
    }

    /**
     * Describes a parameter.
     *
     * @param parameter the parameter
     * @return the description
     */
    public static ParameterDescription of(Parameter<?> parameter) {
        return new ParameterDescription(parameter.name(), parameter.type().getSimpleName(), parameter.isOptional(),
                parameter.isGreedy(), parameter.description());
    }
}
