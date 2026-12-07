package edu.unam.talleres;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "edu.unam.talleres",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

    @ArchTest
    static final ArchRule sinCiclosEntrePaquetes = slices()
            .matching("edu.unam.talleres.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule capas = layeredArchitecture()
            .consideringAllDependencies()
            .layer("controlador").definedBy("edu.unam.talleres.controlador..")
            .layer("servicio").definedBy("edu.unam.talleres.servicio..")
            .layer("modelo").definedBy("edu.unam.talleres.modelo..")
            .layer("repositorio").definedBy("edu.unam.talleres.repositorio..")
            .layer("dto").definedBy("edu.unam.talleres.dto..")
            .whereLayer("controlador").mayNotBeAccessedByAnyLayer()
            .whereLayer("servicio").mayOnlyBeAccessedByLayers("controlador")
            .whereLayer("repositorio").mayOnlyBeAccessedByLayers("servicio")
            .whereLayer("modelo").mayOnlyBeAccessedByLayers("controlador", "servicio", "repositorio")
            .whereLayer("dto").mayOnlyBeAccessedByLayers("controlador", "servicio");

    @ArchTest
    static final ArchRule controladoresNoUsanEntidades = noClasses()
            .that().resideInAPackage("edu.unam.talleres.controlador..")
            .should().dependOnClassesThat().areAnnotatedWith(Entity.class);

    @ArchTest
    static final ArchRule modeloNoDependeDeSpringNiDeJte = noClasses()
            .that().resideInAPackage("edu.unam.talleres.modelo..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "gg.jte..");
}
