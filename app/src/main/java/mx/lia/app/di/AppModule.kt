package mx.lia.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import mx.lia.app.data.LiaDatabase
import mx.lia.app.sharing.DemoSharingRepository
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

    /** Cambia aquí por la implementación en la nube (Supabase) cuando esté lista: ver backend/README.md */
    @Provides @Singleton
    fun sharing(): SharingRepository = DemoSharingRepository()
}
