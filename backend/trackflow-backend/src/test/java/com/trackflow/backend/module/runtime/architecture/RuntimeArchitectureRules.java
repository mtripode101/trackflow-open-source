package com.trackflow.backend.module.runtime.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import java.util.Map;
import java.util.stream.Collectors;
import com.tngtech.archunit.lang.ArchRule;
import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

final class RuntimeArchitectureRules {

    static final String RUNTIME =
            "com.trackflow.backend.module.runtime";

    static final String API = RUNTIME + ".api";
    static final String APPLICATION = RUNTIME + ".application";
    static final String FACADE = APPLICATION + ".facade";
    static final String PERSISTENCE =
            RUNTIME + ".infrastructure.persistence";

    static final List<String> CONTROLLERS = List.of(
            "ApplicationController",
            "RecordRuntimeController",
            "TemplateAdminController",
            "TemplateMetadataController",
            "RuntimeTemplateController"
    );

    static final List<String> FACADE_INTERFACES = List.of(
            "ApplicationFacade",
            "RecordRuntimeFacade",
            "TemplateAdminFacade",
            "TemplateMetadataFacade",
            "RuntimeApplicationFacade"
    );

    static final List<String> FACADE_IMPLEMENTATIONS = List.of(
            "DefaultApplicationFacade",
            "DefaultRecordRuntimeFacade",
            "DefaultTemplateAdminFacade",
            "DefaultTemplateMetadataFacade",
            "DefaultRuntimeApplicationFacade"
    );

    static final ArchRule CONTROLLERS_MUST_NOT_ACCESS_SERVICES =
            noClasses()
                    .that()
                    .haveSimpleNameEndingWith("Controller")
                    .should()
                    .dependOnClassesThat()
                    .haveSimpleNameEndingWith("Service")
                    .orShould()
                    .dependOnClassesThat()
                    .haveSimpleNameEndingWith("ServiceImpl");

    static final ArchRule CONTROLLERS_MUST_NOT_ACCESS_REPOSITORIES =
            noClasses()
                    .that()
                    .haveSimpleNameEndingWith("Controller")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage(PERSISTENCE + "..");

    static final ArchRule FACADES_MUST_NOT_ACCESS_REPOSITORIES =
            noClasses()
                    .that()
                    .haveSimpleNameEndingWith("Facade")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage(PERSISTENCE + "..");

    static final ArchRule CONTROLLERS_MUST_NOT_ACCESS_CONCRETE_FACADES =
            noClasses()
                    .that()
                    .haveSimpleNameEndingWith("Controller")
                    .should()
                    .dependOnClassesThat(
                            com.tngtech.archunit.core.domain.JavaClass.Predicates
                                    .resideInAPackage(FACADE)
                                    .and(com.tngtech.archunit.core.domain.JavaClass.Predicates
                                            .simpleNameStartingWith("Default"))
                    );

    static final ArchRule FACADES_MUST_NOT_ACCESS_PERSISTENCE =
            noClasses()
                    .that()
                    .haveSimpleNameEndingWith("Facade")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "jakarta.persistence..",
                            "javax.persistence..",
                            "org.springframework.jdbc.."
                    );

    static final ArchRule FACADES_MUST_NOT_BE_CONTROLLERS =
            noClasses()
                    .that()
                    .haveSimpleNameEndingWith("Facade")
                    .should()
                    .beAnnotatedWith(
                            "org.springframework.web.bind.annotation.RestController"
                    )
                    .orShould()
                    .beAnnotatedWith(
                            "org.springframework.stereotype.Controller"
                    )
                    .orShould()
                    .beAnnotatedWith("org.springframework.web.bind.annotation.RequestMapping")
                    .orShould()
                    .beAnnotatedWith("org.springframework.web.bind.annotation.GetMapping")
                    .orShould()
                    .beAnnotatedWith("org.springframework.web.bind.annotation.PostMapping")
                    .orShould()
                    .beAnnotatedWith("org.springframework.web.bind.annotation.PutMapping")
                    .orShould()
                    .beAnnotatedWith("org.springframework.web.bind.annotation.PatchMapping")
                    .orShould()
                    .beAnnotatedWith("org.springframework.web.bind.annotation.DeleteMapping");

    static final List<ArchRule> DEPENDENCY_RULES = List.of(
            CONTROLLERS_MUST_NOT_ACCESS_SERVICES,
            CONTROLLERS_MUST_NOT_ACCESS_REPOSITORIES,
            FACADES_MUST_NOT_ACCESS_REPOSITORIES,
            CONTROLLERS_MUST_NOT_ACCESS_CONCRETE_FACADES,
            FACADES_MUST_NOT_ACCESS_PERSISTENCE,
            FACADES_MUST_NOT_BE_CONTROLLERS
    );

    private RuntimeArchitectureRules() {
    }

    static void verify(JavaClasses classes) {
        for (ArchRule rule : DEPENDENCY_RULES) {
            rule.check(classes);
        }
        verifyFacadeContracts(classes);
    }

    static void verifyFacadeContracts(JavaClasses classes) {
        verifyFacadeContracts(
                classes,
                FACADE,
                FACADE_INTERFACES,
                FACADE_IMPLEMENTATIONS
        );
    }

    static void verifyFacadeContracts(
            JavaClasses classes,
            String facadePackage,
            List<String> expectedInterfaces,
            List<String> expectedImplementations
    ) {
        if (expectedInterfaces.size() != expectedImplementations.size()) {
            throw new AssertionError("Facade contract configuration size mismatch");
        }

        Map<String, JavaClass> facades = classes.stream()
                .filter(javaClass -> javaClass.getPackageName().equals(facadePackage))
                .collect(Collectors.toMap(JavaClass::getSimpleName, javaClass -> javaClass));

        for (int i = 0; i < expectedInterfaces.size(); i++) {
            String interfaceName = expectedInterfaces.get(i);
            String implementationName = expectedImplementations.get(i);

            JavaClass facadeInterface = facades.get(interfaceName);
            JavaClass implementation = facades.get(implementationName);

            if (facadeInterface == null || !facadeInterface.isInterface()) {
                throw new AssertionError("Missing facade interface: " + interfaceName);
            }
            if (implementation == null || implementation.isInterface()) {
                throw new AssertionError("Missing facade implementation: " + implementationName);
            }
            if (!implementation.isAssignableTo(facadeInterface.getName())) {
                throw new AssertionError(
                        implementationName + " must implement " + interfaceName
                );
            }
        }

        for (JavaClass javaClass : facades.values()) {
            String name = javaClass.getSimpleName();
            if (javaClass.isInterface() && name.endsWith("Facade")) {
                String expectedImplementation = "Default" + name;
                JavaClass implementation = facades.get(expectedImplementation);

                if (implementation == null
                        || implementation.isInterface()
                        || !implementation.isAssignableTo(javaClass.getName())) {
                    throw new AssertionError(
                            "Missing facade implementation for interface: " + name
                    );
                }
            }
        }

        for (JavaClass javaClass : facades.values()) {
            String name = javaClass.getSimpleName();
            if (!javaClass.isInterface()
                    && name.startsWith("Default")
                    && name.endsWith("Facade")) {
                String expectedInterface = name.substring("Default".length());
                JavaClass facadeInterface = facades.get(expectedInterface);

                if (facadeInterface == null
                        || !facadeInterface.isInterface()
                        || !javaClass.isAssignableTo(facadeInterface.getName())) {
                    throw new AssertionError(
                            name + " must implement " + expectedInterface
                    );
                }
            }
        }
    }
}
