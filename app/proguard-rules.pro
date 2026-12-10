# Conserva la información de tipos genéricos que usan algunas librerías
-keepattributes Signature
-keepattributes *Annotation*

# Quita el aviso «You are using a fake version of the app» de Fossify Commons
-assumenosideeffects class org.fossify.commons.extensions.ActivityKt {
    void showModdedAppWarning(org.fossify.commons.activities.BaseSimpleActivity);
}

# Por si acaso: elimina también las llamadas a los avisos automáticos de donar y valorar
-assumenosideeffects class org.fossify.commons.extensions.SupportPromptKt {
    void showAutomaticSupportPromptIfEligible(android.app.Activity);
}

# Fossify Commons no debe consultar otras apps (Fossify Thank You) ni leer su configuración global:
# todas estas comprobaciones devuelven siempre «no», así que nunca se llega a consultar nada
-assumevalues class org.fossify.commons.extensions.ContextKt {
    boolean isThankYouInstalled(android.content.Context) return false;
    boolean isThankYouFontsSupported(android.content.Context) return false;
    boolean canAccessGlobalConfig(android.content.Context) return false;
    boolean hasThankYouUnlock(android.content.Context) return false;
}
