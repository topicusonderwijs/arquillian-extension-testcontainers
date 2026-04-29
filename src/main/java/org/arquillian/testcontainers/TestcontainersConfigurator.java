/*
 * Copyright The Arquillian Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.arquillian.testcontainers;

import java.util.Map;

import org.jboss.arquillian.config.descriptor.api.ArquillianDescriptor;
import org.jboss.arquillian.core.api.InstanceProducer;
import org.jboss.arquillian.core.api.annotation.ApplicationScoped;
import org.jboss.arquillian.core.api.annotation.Inject;
import org.jboss.arquillian.core.api.annotation.Observes;
import org.jboss.arquillian.test.spi.event.suite.BeforeSuite;

/**
 * Reads the {@code <extension qualifier="testcontainers">} block from {@code arquillian.xml} at suite start and
 * publishes it as an {@code ApplicationScoped} {@link TestcontainersConfiguration}.
 */
public class TestcontainersConfigurator {

    public static final String EXTENSION_QUALIFIER = "testcontainers";
    public static final String PROPERTY_DOCKER_REQUIRED_EXCEPTION_CLASS = "dockerRequiredExceptionClass";

    @Inject
    @ApplicationScoped
    private InstanceProducer<TestcontainersConfiguration> configProducer;

    public void configure(@Observes BeforeSuite event, ArquillianDescriptor descriptor) {
        configProducer.set(readConfig(descriptor));
    }

    public static TestcontainersConfiguration readConfig(final ArquillianDescriptor descriptor) {
        final TestcontainersConfiguration config = new TestcontainersConfiguration();
        final Map<String, String> properties = descriptor.extension(EXTENSION_QUALIFIER).getExtensionProperties();
        config.setDockerRequiredExceptionClass(properties.get(PROPERTY_DOCKER_REQUIRED_EXCEPTION_CLASS));
        return config;
    }
}
