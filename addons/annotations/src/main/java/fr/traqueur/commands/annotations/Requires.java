package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The requirements a sender must meet. Each class is created by its constructor without arguments, unless the
 * plugin gave an instance with {@link Annotations#requirement(Class, fr.traqueur.commands.requirement.Requirement)}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Requires {

    /**
     * The classes of the requirements.
     *
     * @return the classes
     */
    @SuppressWarnings("rawtypes")
    Class<? extends fr.traqueur.commands.requirement.Requirement>[] value();
}
