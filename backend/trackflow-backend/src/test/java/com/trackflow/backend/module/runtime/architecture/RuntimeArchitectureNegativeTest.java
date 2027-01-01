package com.trackflow.backend.module.runtime.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RuntimeArchitectureNegativeTest {

    private static final String INVALID_FIXTURES =
            "com.trackflow.backend.architecture.fixtures.invalid";

    @Test
    void controllerMustNotDependDirectlyOnService() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages(INVALID_FIXTURES);

        EvaluationResult result =
                RuntimeArchitectureRules.CONTROLLERS_MUST_NOT_ACCESS_SERVICES
                        .evaluate(classes);

        assertTrue(result.hasViolation(),
                "ArchUnit must detect Controller -> Service dependency");

        assertFalse(result.getFailureReport().getDetails().isEmpty(),
                "ArchUnit must report the detected violation");

        assertTrue(
                result.getFailureReport().getDetails().stream()
                        .anyMatch(detail -> detail.contains("InvalidServiceDependencyController")
                                && detail.contains("ApplicationService")),
                "ArchUnit must identify the specific Controller -> Service violation"
        );
    }

    @Test
    void controllerMustNotDependDirectlyOnRepository() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages(INVALID_FIXTURES);

        EvaluationResult result =
                RuntimeArchitectureRules.CONTROLLERS_MUST_NOT_ACCESS_REPOSITORIES
                        .evaluate(classes);

        assertTrue(result.hasViolation(),
                "ArchUnit must detect Controller -> Repository dependency");

        assertTrue(
                result.getFailureReport().getDetails().stream()
                        .anyMatch(detail -> detail.contains("InvalidRepositoryDependencyController")
                                && detail.contains("RecordRepository")),
                "ArchUnit must identify the specific Controller -> Repository violation"
        );
    }


    @Test
    void facadeMustNotDependDirectlyOnRepository() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages(INVALID_FIXTURES);

        EvaluationResult result =
                RuntimeArchitectureRules.FACADES_MUST_NOT_ACCESS_REPOSITORIES
                        .evaluate(classes);

        assertTrue(result.hasViolation(),
                "ArchUnit must detect Facade -> Repository dependency");

        assertTrue(
                result.getFailureReport().getDetails().stream()
                        .anyMatch(detail -> detail.contains("InvalidRepositoryDependencyFacade")
                                && detail.contains("RecordRepository")),
                "ArchUnit must identify the specific Facade -> Repository violation"
        );
    }


    @Test
    void controllerMustNotDependOnConcreteFacade() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages(INVALID_FIXTURES);

        EvaluationResult result =
                RuntimeArchitectureRules.CONTROLLERS_MUST_NOT_ACCESS_CONCRETE_FACADES
                        .evaluate(classes);

        assertTrue(result.hasViolation(),
                "ArchUnit must detect Controller -> concrete Facade dependency");

        assertTrue(
                result.getFailureReport().getDetails().stream()
                        .anyMatch(detail -> detail.contains("InvalidConcreteFacadeDependencyController")
                                && detail.contains("DefaultApplicationFacade")),
                "ArchUnit must identify the specific concrete Facade dependency"
        );
    }


    @Test
    void facadeImplementationMustImplementItsInterface() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages(INVALID_FIXTURES);

        AssertionError error = assertThrows(
                AssertionError.class,
                () -> RuntimeArchitectureRules.verifyFacadeContracts(
                        classes,
                        INVALID_FIXTURES,
                        List.of("InvalidContractFacade"),
                        List.of("DefaultInvalidContractFacade")
                )
        );

        assertEquals(
                "DefaultInvalidContractFacade must implement InvalidContractFacade",
                error.getMessage(),
                "The validator must reject the specific invalid facade contract"
        );
    }


    @Test
    void facadeMustNotDependOnPersistenceInfrastructure() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages(INVALID_FIXTURES);

        EvaluationResult result =
                RuntimeArchitectureRules.FACADES_MUST_NOT_ACCESS_PERSISTENCE
                        .evaluate(classes);

        assertTrue(result.hasViolation(),
                "ArchUnit must detect Facade -> persistence infrastructure dependency");

        assertTrue(
                result.getFailureReport().getDetails().stream()
                        .anyMatch(detail -> detail.contains("InvalidPersistenceInfrastructureFacade")
                                && detail.contains("EntityManager")),
                "ArchUnit must identify the specific persistence infrastructure violation"
        );
    }

}
