package com.florahome.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<RoomEntity>

    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun getById(id: Long): RoomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(room: RoomEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rooms: List<RoomEntity>)

    @Update
    suspend fun update(room: RoomEntity)

    @Delete
    suspend fun delete(room: RoomEntity)

    @Query("DELETE FROM rooms")
    suspend fun deleteAll()
}

@Dao
interface ZoneDao {
    @Query("SELECT * FROM zones ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones WHERE roomId = :roomId ORDER BY sortOrder ASC, id ASC")
    fun observeByRoom(roomId: Long): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<ZoneEntity>

    @Query("SELECT * FROM zones WHERE id = :id")
    suspend fun getById(id: Long): ZoneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(zone: ZoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(zones: List<ZoneEntity>)

    @Update
    suspend fun update(zone: ZoneEntity)

    @Delete
    suspend fun delete(zone: ZoneEntity)

    @Query("DELETE FROM zones")
    suspend fun deleteAll()
}

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_species ORDER BY isCustom DESC, name ASC")
    fun observeAll(): Flow<List<CatalogSpeciesEntity>>

    @Query("SELECT * FROM catalog_species ORDER BY isCustom DESC, name ASC")
    suspend fun getAll(): List<CatalogSpeciesEntity>

    @Query("SELECT COUNT(*) FROM catalog_species")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(species: CatalogSpeciesEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(species: List<CatalogSpeciesEntity>)

    @Update
    suspend fun update(species: CatalogSpeciesEntity)

    @Delete
    suspend fun delete(species: CatalogSpeciesEntity)

    @Query("DELETE FROM catalog_species")
    suspend fun deleteAll()
}

@Dao
interface PlantDao {
    @Query("SELECT * FROM plants ORDER BY zIndex ASC, id ASC")
    fun observeAll(): Flow<List<PlantEntity>>

    @Query("SELECT * FROM plants WHERE zoneId = :zoneId ORDER BY zIndex ASC, id ASC")
    fun observeByZone(zoneId: Long): Flow<List<PlantEntity>>

    @Query("SELECT * FROM plants ORDER BY id ASC")
    suspend fun getAll(): List<PlantEntity>

    @Query("SELECT * FROM plants WHERE id = :id")
    suspend fun getById(id: Long): PlantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plant: PlantEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plants: List<PlantEntity>)

    @Update
    suspend fun update(plant: PlantEntity)

    @Delete
    suspend fun delete(plant: PlantEntity)

    @Query("DELETE FROM plants")
    suspend fun deleteAll()
}

@Dao
interface CareLogDao {
    @Query("SELECT * FROM care_logs ORDER BY performedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs WHERE plantId = :plantId ORDER BY performedAt DESC LIMIT 30")
    fun observeByPlant(plantId: Long): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs ORDER BY performedAt DESC")
    suspend fun getAll(): List<CareLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: CareLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<CareLogEntity>)

    @Query("DELETE FROM care_logs")
    suspend fun deleteAll()
}
