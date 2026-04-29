/*
 * Copyright The Arquillian Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.arquillian.testcontainers;

/**
 * Extension-wide configuration read from the {@code <extension qualifier="testcontainers">} block in
 * {@code arquillian.xml}.
 */
public class TestcontainersConfiguration {

    private String dockerRequiredExceptionClass;

    public String getDockerRequiredExceptionClass() {
        return dockerRequiredExceptionClass;
    }

    public void setDockerRequiredExceptionClass(final String dockerRequiredExceptionClass) {
        this.dockerRequiredExceptionClass = dockerRequiredExceptionClass;
    }
}
