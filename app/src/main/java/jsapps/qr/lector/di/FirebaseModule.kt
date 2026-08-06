package jsapps.qr.lector.di

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore

import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore {
        val firestore = Firebase.firestore

        val settings = firestoreSettings {
            // Al definir 'persistentCacheSettings', Firebase entiende
            // automáticamente que la persistencia debe estar activa.
            setLocalCacheSettings(persistentCacheSettings {})
        }

        firestore.firestoreSettings = settings
        return firestore
    }
}