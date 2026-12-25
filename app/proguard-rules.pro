# Reglas para la versión final (R8). kotlinx.serialization y Retrofit traen sus propias reglas;
# aquí solo se cuida que los modelos que vienen del BFF no pierdan sus serializadores.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclassmembers @kotlinx.serialization.Serializable class cl.emprendulce.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class cl.emprendulce.app.**$$serializer { *; }
