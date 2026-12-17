package fr.traqueur.commands.requirement;

import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.message.MessageKeys;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * A condition the sender must meet to run a command, checked after the permission.
 * <p>
 * When the sender does not meet it, the library sends {@link #failure(Object)}: by default the
 * {@link MessageKeys#REQUIREMENT_FAILED} message with the {@link #name()} of the requirement.
 * A requirement should be cheap and give the same answer when asked twice in a row: a combined requirement
 * asks its parts again to tell which one failed.
 * </p>
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface Requirement<S> {

    /**
     * Creates a requirement from a condition and the message sent when the sender does not meet it.
     *
     * @param condition the condition
     * @param failure   the message
     * @param <S>       the type of the sender
     * @return the requirement
     */
    static <S> Requirement<S> of(Predicate<? super S> condition, Message failure) {
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(failure, "failure");
        return new Requirement<>() {
            @Override
            public boolean test(S sender) {
                return condition.test(sender);
            }

            @Override
            public Message failure(S sender) {
                return failure;
            }
        };
    }

    /**
     * Tells whether the sender meets the requirement.
     *
     * @param sender the sender
     * @return {@code true} if the sender may run the command
     */
    boolean test(S sender);

    /**
     * Returns the name of the requirement, given to the default failure message.
     *
     * @return the name: by default the simple name of the class, or {@code "requirement"} for a lambda or an
     *         anonymous class
     */
    default String name() {
        Class<?> type = getClass();
        return type.isHidden() || type.isAnonymousClass() || type.isSynthetic() ? "requirement" : type.getSimpleName();
    }

    /**
     * Returns the message sent when the sender does not meet the requirement.
     *
     * @param sender the sender who does not meet it
     * @return the message
     */
    default Message failure(S sender) {
        return MessageKeys.REQUIREMENT_FAILED.with("requirement", name());
    }

    /**
     * Returns a requirement met when both this one and another are met. When it is not, the failure is the
     * one of the first requirement not met.
     *
     * @param other the other requirement
     * @return the combined requirement
     */
    default Requirement<S> and(Requirement<S> other) {
        Objects.requireNonNull(other, "other");
        Requirement<S> first = this;
        return new Requirement<>() {
            @Override
            public boolean test(S sender) {
                return first.test(sender) && other.test(sender);
            }

            @Override
            public String name() {
                return first.name() + " and " + other.name();
            }

            @Override
            public Message failure(S sender) {
                return first.test(sender) ? other.failure(sender) : first.failure(sender);
            }
        };
    }

    /**
     * Returns a requirement met when this one or another is met. When neither is, the failure is the one of
     * this requirement.
     *
     * @param other the other requirement
     * @return the combined requirement
     */
    default Requirement<S> or(Requirement<S> other) {
        Objects.requireNonNull(other, "other");
        Requirement<S> first = this;
        return new Requirement<>() {
            @Override
            public boolean test(S sender) {
                return first.test(sender) || other.test(sender);
            }

            @Override
            public String name() {
                return first.name() + " or " + other.name();
            }

            @Override
            public Message failure(S sender) {
                return first.failure(sender);
            }
        };
    }

    /**
     * Returns a requirement met when this one is not.
     *
     * @param failure the message sent when this requirement is met
     * @return the negated requirement
     */
    default Requirement<S> negate(Message failure) {
        Objects.requireNonNull(failure, "failure");
        Requirement<S> requirement = this;
        return of(sender -> !requirement.test(sender), failure);
    }
}
