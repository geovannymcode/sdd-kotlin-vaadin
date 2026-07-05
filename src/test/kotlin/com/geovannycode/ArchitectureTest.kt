package com.geovannycode

import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses

@AnalyzeClasses(
    packages = ["com.geovannycode"],
    importOptions = [ImportOption.DoNotIncludeTests::class]
)
class ArchitectureTest {

    @ArchTest
    val `classes outside internal must not depend on internal classes`: ArchRule =
        noClasses()
            .that().resideOutsideOfPackages("com.geovannycode..internal..")
            .should().dependOnClassesThat()
            .resideInAPackage("com.geovannycode..internal..")
            .allowEmptyShould(true)
}
