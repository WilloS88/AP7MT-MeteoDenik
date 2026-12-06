package cz.utb.meteodenik.di

import android.content.Context
import android.util.Log
import androidx.room.Room
import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MeteoDatabaze
import cz.utb.meteodenik.data.local.ZaznamDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabazeModul {

    @Provides
    @Singleton
    fun poskytniDatabazi(@ApplicationContext kontext: Context): MeteoDatabaze {
        Log.d("Databaze", "poskytniDatabazi: vytvarim MeteoDatabaze")
        return Room.databaseBuilder(kontext, MeteoDatabaze::class.java, "meteo.db").build()
    }

    @Provides
    fun poskytniMestoDao(databaze: MeteoDatabaze): MestoDao = databaze.mestoDao()

    @Provides
    fun poskytniZaznamDao(databaze: MeteoDatabaze): ZaznamDao = databaze.zaznamDao()
}
