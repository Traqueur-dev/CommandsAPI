package fr.traqueur.commands.annotations.internal;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Calls a method through a handle made once. What the method throws comes out as it is, not wrapped.
 */
final class MethodInvoker {

    private final MethodHandle handle;

    private MethodInvoker(MethodHandle handle) {
        this.handle = handle;
    }

    static MethodInvoker of(Method method, Object instance, String path) {
        try {
            method.setAccessible(true);
            MethodHandle handle = MethodHandles.lookup().unreflect(method);
            return new MethodInvoker(Modifier.isStatic(method.getModifiers()) ? handle : handle.bindTo(instance));
        } catch (IllegalAccessException | InaccessibleObjectException e) {
            throw AnnotationError.of(path, method, "the method cannot be called: " + e.getMessage());
        }
    }

    Object invoke(Object... arguments) throws Exception {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (Exception | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
