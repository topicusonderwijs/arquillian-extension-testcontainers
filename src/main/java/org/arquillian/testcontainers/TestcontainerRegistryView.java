/*
 * Copyright The Arquillian Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.arquillian.testcontainers;

import java.lang.annotation.Annotation;
import java.util.List;

import org.arquillian.testcontainers.api.Testcontainer;
import org.arquillian.testcontainers.api.TestcontainerScope;
import org.testcontainers.containers.GenericContainer;

/**
 * A unified view over both the suite-scoped and class-scoped {@link TestcontainerRegistry} instances, routing
 * container lookup and creation to the appropriate registry based on the container's configured
 * {@link TestcontainerScope scope}.
 * <p>
 * This class exists because Arquillian's {@link org.jboss.arquillian.core.api.Instance Instance&lt;T&gt;} injection
 * in {@link org.jboss.arquillian.test.spi.TestEnricher TestEnricher} services cannot carry scope annotations
 * ({@code @SuiteScoped}/{@code @ClassScoped}). Injecting {@code Instance<TestcontainerRegistry>} directly would
 * always resolve to the most-specific (class) scope, making it impossible to reach the suite registry. This distinct
 * type is produced as {@code @ClassScoped} and provides a single injection point that holds references to both
 * registries.
 *
 * @author Radoslav Husar
 */
public class TestcontainerRegistryView {

    private final TestcontainerRegistry suiteRegistry;
    private final TestcontainerRegistry classRegistry;

    TestcontainerRegistryView(final TestcontainerRegistry suiteRegistry, final TestcontainerRegistry classRegistry) {
        this.suiteRegistry = suiteRegistry;
        this.classRegistry = classRegistry;
    }

    GenericContainer<?> lookupOrCreate(final Class<GenericContainer<?>> type, final Testcontainer testcontainer,
            final List<Annotation> qualifiers) {
        if (testcontainer.scope() == TestcontainerScope.SUITE) {
            return suiteRegistry.lookupOrCreate(type, testcontainer, qualifiers);
        }
        return classRegistry.lookupOrCreate(type, testcontainer, qualifiers);
    }

    /**
     * Register a pre-built container in the registry of the given scope. The container becomes reachable by
     * type-based {@code @Testcontainer} field injection at that scope, and the upstream lifecycle handling treats it
     * like any other managed container — {@code startContainer} skips already-running instances via
     * {@code isRunning()}, and the scope-appropriate stop observer stops it with the usual lifecycle events fired.
     *
     * <p>
     * Used by callers that need to start a container earlier than the upstream lifecycle allows (e.g. when an
     * arquillian {@code DeployableContainer} depends on a testcontainer being reachable at {@code BeforeStart}).
     *
     * @param container a fully configured (typically already-started) {@link GenericContainer}
     * @param scope     the {@link TestcontainerScope scope} the container should live in
     */
    public void register(final GenericContainer<?> container, final TestcontainerScope scope) {
        registryFor(scope).register(container, scope);
    }

    /**
     * Remove a previously-registered container from whichever registry contains it.
     *
     * @param container the container instance to remove
     * @return {@code true} if the container was present and removed
     */
    public boolean unregister(final GenericContainer<?> container) {
        return suiteRegistry.unregister(container) || classRegistry.unregister(container);
    }

    private TestcontainerRegistry registryFor(final TestcontainerScope scope) {
        return scope == TestcontainerScope.SUITE ? suiteRegistry : classRegistry;
    }

    TestcontainerRegistry suiteRegistry() {
        return suiteRegistry;
    }

    TestcontainerRegistry classRegistry() {
        return classRegistry;
    }
}
