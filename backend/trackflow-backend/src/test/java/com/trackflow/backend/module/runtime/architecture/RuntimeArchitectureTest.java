package com.trackflow.backend.module.runtime.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

class RuntimeArchitectureTest {

    @Test
    void runtimeModuleRespectsArchitectureRules() {
        JavaClasses runtimeClasses = new ClassFileImporter()
                .importPackages(RuntimeArchitectureRules.RUNTIME);

        RuntimeArchitectureRules.verify(runtimeClasses);
    }
}
