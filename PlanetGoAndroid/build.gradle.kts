// Archivo de build raíz: los plugins se declaran aquí y se aplican en los módulos.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}

// iCloud ("Escritorio y Documentos") duplica archivos dentro de build/ (p. ej. "ic_launcher_foreground 3.xml")
// y la compilación falla. Las carpetas que terminan en ".nosync" no se sincronizan, así que compilamos ahí.
allprojects {
    layout.buildDirectory.set(layout.projectDirectory.dir("build.nosync"))
}
