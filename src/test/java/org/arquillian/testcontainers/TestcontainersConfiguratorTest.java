/*
 * Copyright The Arquillian Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.arquillian.testcontainers;

import org.jboss.arquillian.config.descriptor.api.ArquillianDescriptor;
import org.jboss.shrinkwrap.descriptor.api.Descriptors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestcontainersConfiguratorTest {

    @Test
    public void readsDockerRequiredExceptionClassFromExtensionBlock() {
        final ArquillianDescriptor descriptor = Descriptors.create(ArquillianDescriptor.class);
        descriptor.extension(TestcontainersConfigurator.EXTENSION_QUALIFIER)
                .property(TestcontainersConfigurator.PROPERTY_DOCKER_REQUIRED_EXCEPTION_CLASS,
                        "java.lang.RuntimeException");

        final TestcontainersConfiguration config = TestcontainersConfigurator.readConfig(descriptor);

        Assertions.assertEquals("java.lang.RuntimeException", config.getDockerRequiredExceptionClass());
    }

    @Test
    public void missingExtensionBlockYieldsEmptyConfig() {
        final ArquillianDescriptor descriptor = Descriptors.create(ArquillianDescriptor.class);

        final TestcontainersConfiguration config = TestcontainersConfigurator.readConfig(descriptor);

        Assertions.assertNull(config.getDockerRequiredExceptionClass());
    }
}
