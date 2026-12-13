package jsapps.qr.lector.core.session.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import jsapps.qr.lector.core.common.IoDispatcher
import jsapps.qr.lector.core.session.DataCipher
import jsapps.qr.lector.core.session.EncryptedSecureStateSerializer
import jsapps.qr.lector.core.session.KeystoreCipher
import jsapps.qr.lector.core.session.SecureState
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionStartListener
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionModule {

    @Multibinds
    abstract fun sessionEndListeners(): Set<SessionEndListener>

    @Multibinds
    abstract fun sessionStartListeners(): Set<SessionStartListener>

    companion object {

        @Provides
        @Singleton
        fun provideDataCipher(): DataCipher = KeystoreCipher()

        @Provides
        @Singleton
        fun provideSecureDataStore(
            @ApplicationContext context: Context,
            cipher: DataCipher,
            @IoDispatcher ioDispatcher: CoroutineDispatcher,
        ): DataStore<SecureState> = DataStoreFactory.create(
            serializer = EncryptedSecureStateSerializer(cipher),
            corruptionHandler = ReplaceFileCorruptionHandler { SecureState() },
            scope = CoroutineScope(ioDispatcher + SupervisorJob()),
            produceFile = { context.dataStoreFile("secure_store.bin") },
        )
    }
}
