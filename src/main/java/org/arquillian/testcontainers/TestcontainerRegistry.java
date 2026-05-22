/*
 * Copyright The Arquillian Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.arquillian.testcontainers;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.arquillian.testcontainers.api.Testcontainer;
import org.arquillian.testcontainers.api.TestcontainerScope;
import org.testcontainers.containers.GenericContainer;

/**
 * A registry to store the testcontainer descriptions.
 */
public class TestcontainerRegistry implements Iterable<TestcontainerDescription> {
    private final List<TestcontainerDescription> containers;

    TestcontainerRegistry() {
        containers = new CopyOnWriteArrayList<>();
    }

    /**
     * Lookup the container in the test container instances. If more than one container is found for the type or
     * qualifier, an {@link IllegalArgumentException} is thrown.
     *
     * @param type          the type to lookup
     * @param testcontainer the test container annotation
     * @param qualifiers    any qualifying annotations
     *
     * @return the generic type
     */
    GenericContainer<?> lookupOrCreate(final Class<GenericContainer<?>> type, final Testcontainer testcontainer,
            final List<Annotation> qualifiers) {
        final String name = testcontainer.name();
        GenericContainer<?> result = name.isEmpty() ? lookup(type, qualifiers) : lookup(name);
        if (result == null) {
            try {
                final Constructor<? extends GenericContainer<?>> constructor = getConstructor(type, testcontainer);
                result = constructor.newInstance();
                final TestcontainerDescription description = new TestcontainerDescription(testcontainer, result);
                if (!name.isEmpty()) {
                    for (TestcontainerDescription containerDesc : this.containers) {
                        if (name.equals(containerDesc.name)) {
                            throw new IllegalArgumentException(
                                    String.format("A container with name \"%s\" is already registered", name));
                        }
                    }
                }
                this.containers.add(description);
            } catch (NoSuchMethodException | InstantiationException | IllegalAccessException | InvocationTargetException e) {
                throw new IllegalArgumentException(String.format("Could create container %s", type.getName()), e);
            }
        }
        return result;
    }

    /**
     * Lookup a container by name.
     *
     * @param name the container name
     *
     * @return the container instance, or {@code null} if {@code name} is {@code null}/empty or no container with that
     *             name is registered
     */
    public GenericContainer<?> lookup(final String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (TestcontainerDescription containerDesc : this.containers) {
            if (containerDesc.name.equals(name)) {
                return containerDesc.instance;
            }
        }
        return null;
    }

    /**
     * Register a pre-built container in this registry. The container is added with an empty name so it is reachable
     * by type-based {@code @Testcontainer} field injection, and with {@code value=true} so the lifecycle handling
     * treats it like any other managed container — {@code startContainer} sees it as already running (via
     * {@code isRunning()}) and skips start, while the scope-appropriate stop event stops it with the usual lifecycle
     * events. The synthetic {@code @Testcontainer} attached to the description carries the given {@code scope}.
     *
     * <p>
     * Use this when injecting the suite- or class-scoped {@link TestcontainerRegistry} directly (e.g. at
     * {@code BeforeSuite}, where the {@link TestcontainerRegistryView} is not yet available). Callers that already
     * have the view can use its scope-routed
     * {@link TestcontainerRegistryView#register(GenericContainer, TestcontainerScope) register} convenience instead.
     *
     * @param container a fully configured (and typically already-started) {@link GenericContainer}
     * @param scope     the scope to attach to the synthetic {@code @Testcontainer} annotation
     */
    public void register(final GenericContainer<?> container, final TestcontainerScope scope) {
        this.containers.add(new TestcontainerDescription(synthetic(scope), container));
    }

    /**
     * Remove a previously-registered container from this registry by reference.
     *
     * @return {@code true} if the container was present and removed
     */
    public boolean unregister(final GenericContainer<?> container) {
        return this.containers.removeIf(desc -> desc.instance == container);
    }

    /**
     * Typed lookup by name. Throws {@link IllegalArgumentException} if a container with the given name is registered
     * but its runtime type is not assignable to {@code type}.
     *
     * @param name the container name
     * @param type the expected container type
     *
     * @return the container cast to {@code type}, or {@code null} if no container with the given name is registered
     */
    public <T extends GenericContainer<?>> T lookup(final String name, final Class<T> type) {
        final GenericContainer<?> container = lookup(name);
        if (container == null) {
            return null;
        }
        if (!type.isInstance(container)) {
            throw new IllegalArgumentException(
                    String.format("Container with name '%s' is of type %s, which is not assignable to %s",
                            name, container.getClass().getName(), type.getName()));
        }
        return type.cast(container);
    }

    /**
     * Lookup the container in the test container instances. If more than one container is found for the type or
     * qualifier, an {@link IllegalArgumentException} is thrown.
     *
     * @param type       the type to lookup
     * @param qualifiers any qualifying annotations
     *
     * @return the generic type
     */
    GenericContainer<?> lookup(final Class<?> type, final List<Annotation> qualifiers) {
        final List<TestcontainerDescription> foundContainers = new ArrayList<>();
        if (qualifiers.isEmpty()) {
            for (TestcontainerDescription containerDesc : this.containers) {
                if (containerDesc.name.isEmpty() && type.isAssignableFrom(containerDesc.instance.getClass())) {
                    foundContainers.add(containerDesc);
                }
            }
        } else {
            for (TestcontainerDescription containerDesc : this.containers) {
                for (Annotation qualifier : qualifiers) {
                    if (containerDesc.name.isEmpty() && type.isAssignableFrom(containerDesc.instance.getClass())
                            && type.isAnnotationPresent(qualifier.annotationType())) {
                        foundContainers.add(containerDesc);
                    }
                }
            }
        }
        if (foundContainers.isEmpty()) {
            return null;
        }
        if (foundContainers.size() > 1) {
            throw new IllegalArgumentException(
                    String.format("Multiple containers found for type %s: %s", type, foundContainers));
        }
        return foundContainers.get(0).instance;
    }

    /**
     * @return an iterator for the container instances
     */
    @Override
    public Iterator<TestcontainerDescription> iterator() {
        return containers.iterator();
    }

    /**
     * Build a synthetic {@link Testcontainer} annotation that mirrors the attributes expected for a registered
     * pre-built container: empty name (type-based lookup), {@code value=true} (managed), default type, and the
     * caller-provided scope.
     */
    private static Testcontainer synthetic(final TestcontainerScope scope) {
        return new Testcontainer() {
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return Testcontainer.class;
            }

            @Override
            public boolean value() {
                return true;
            }

            @Override
            public Class<? extends GenericContainer> type() {
                return GenericContainer.class;
            }

            @Override
            public String name() {
                return "";
            }

            @Override
            public TestcontainerScope scope() {
                return scope;
            }
        };
    }

    private static Constructor<? extends GenericContainer<?>> getConstructor(final Class<GenericContainer<?>> type,
            final Testcontainer testcontainer) throws NoSuchMethodException {
        @SuppressWarnings("unchecked")
        Class<? extends GenericContainer<?>> constructType = (testcontainer.type() == GenericContainer.class) ? type
                : (Class<? extends GenericContainer<?>>) testcontainer.type();
        if (constructType.isInterface()) {
            throw new IllegalArgumentException(
                    String.format("Type %s is an interface and cannot be created.", constructType));
        }
        return constructType.getConstructor();
    }
}
