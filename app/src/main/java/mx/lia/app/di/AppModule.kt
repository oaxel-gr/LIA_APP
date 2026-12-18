package mx.lia.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import mx.lia.app.data.LiaDatabase
import mx.lia.app.data.SettingsStore
import mx.lia.app.sharing.SmartSharingRepository
import mx.lia.app.sharing.SharingRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun db(@ApplicationContext c: Context): LiaDatabase =
        Room.databaseBuilder(c, LiaDatabase::class.java, "lia.db").fallbackToDestructiveMigration().build()

    @Provides fun places(d: LiaDatabase) = d.places()
    @Provides fun alerts(d: LiaDatabase) = d.alerts()
    @Provides fun messages(d: LiaDatabase) = d.messages()
    @Provides fun contacts(d: LiaDatabase) = d.contacts()
    @Provides fun routes(d: LiaDatabase) = d.routes()

    /** Usa Supabase REST si se configura URL + Anon Key en Perfil → Claves e integraciones. */
    @Provides @Singleton
    fun sharing(settingsStore: SettingsStore): SharingRepository = SmartSharingRepository(settingsStore)
}
