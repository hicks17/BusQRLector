package jsapps.qr.lector.core.network

/** Marca un endpoint de Retrofit que no lleva `Authorization` (solo `POST /app/login`). */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class PublicEndpoint
