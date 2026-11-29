package com.luisamezcuadev.cimamx.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class SmnDao {
    @Query("SELECT ides, estado FROM smn_daily WHERE ndia = 0 GROUP BY ides ORDER BY estado")
    abstract suspend fun estados(): List<EstadoRow>

    @Query("SELECT ides, idmun, municipio, estado, lat, lon FROM smn_daily WHERE ides = :ides AND ndia = 0 ORDER BY municipio")
    abstract suspend fun municipiosDe(ides: Int): List<MunicipioRow>

    @Query("SELECT ides, idmun, municipio, estado, lat, lon FROM smn_daily WHERE ndia = 0")
    abstract suspend fun todosLosMunicipios(): List<MunicipioRow>

    @Query("SELECT * FROM smn_daily WHERE ides = :ides AND idmun = :idmun ORDER BY ndia")
    abstract suspend fun pronostico(ides: Int, idmun: Int): List<SmnDailyEntity>

    @Query("SELECT MAX(fetchedAt) FROM smn_daily")
    abstract suspend fun ultimaDescarga(): Long?

    @Query("DELETE FROM smn_daily")
    abstract suspend fun borrarTodo()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertar(filas: List<SmnDailyEntity>)

    @Transaction
    open suspend fun reemplazarTodo(filas: List<SmnDailyEntity>) {
        borrarTodo()
        insertar(filas)
    }
}