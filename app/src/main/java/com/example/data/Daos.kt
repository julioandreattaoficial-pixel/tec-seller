package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalidadeDao {
    @Query("SELECT * FROM localidades ORDER BY nomeLocalidade COLLATE NOCASE ASC, municipio COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<LocalidadeEntity>>

    @Query("SELECT * FROM localidades")
    suspend fun getAllSnapshot(): List<LocalidadeEntity>

    @Query("SELECT * FROM localidades WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LocalidadeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(localidade: LocalidadeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(localidades: List<LocalidadeEntity>)

    @Query("DELETE FROM localidades WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ClienteDao {
    @Query("SELECT * FROM clientes ORDER BY nome COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ClienteEntity>>

    @Query("SELECT * FROM clientes")
    suspend fun getAllSnapshot(): List<ClienteEntity>

    @Query("SELECT * FROM clientes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ClienteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cliente: ClienteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(clientes: List<ClienteEntity>)

    @Query("DELETE FROM clientes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EventoTimelineDao {
    @Query("SELECT * FROM cliente_eventos_timeline ORDER BY dataIso DESC, createdAt DESC")
    fun observeAll(): Flow<List<EventoTimelineEntity>>

    @Query("SELECT * FROM cliente_eventos_timeline")
    suspend fun getAllSnapshot(): List<EventoTimelineEntity>

    @Query("SELECT * FROM cliente_eventos_timeline WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventoTimelineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(evento: EventoTimelineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(eventos: List<EventoTimelineEntity>)

    @Query("SELECT * FROM cliente_eventos_timeline WHERE clienteId = :clienteId")
    suspend fun getByClienteId(clienteId: String): List<EventoTimelineEntity>

    @Query("DELETE FROM cliente_eventos_timeline WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM cliente_eventos_timeline WHERE clienteId = :clienteId")
    suspend fun deleteByClienteId(clienteId: String)
}

@Dao
interface TabelaSalvaDao {
    @Query("SELECT * FROM tabelas_salvas ORDER BY nome COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TabelaSalvaEntity>>

    @Query("SELECT * FROM tabelas_salvas")
    suspend fun getAllSnapshot(): List<TabelaSalvaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tabela: TabelaSalvaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tabelas: List<TabelaSalvaEntity>)

    @Query("DELETE FROM tabelas_salvas WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TipoDemandaDao {
    @Query("SELECT * FROM tipos_demanda ORDER BY ordemAtalho ASC, nome COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TipoDemandaEntity>>

    @Query("SELECT * FROM tipos_demanda")
    suspend fun getAllSnapshot(): List<TipoDemandaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tipo: TipoDemandaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(tipos: List<TipoDemandaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tipos: List<TipoDemandaEntity>)

    @Query("SELECT COUNT(*) FROM tipos_demanda")
    suspend fun count(): Int
}

@Dao
interface DemandaDao {
    @Query("SELECT * FROM demandas ORDER BY prazoFinalDataIso ASC, dataInclusao DESC")
    fun observeAll(): Flow<List<DemandaEntity>>

    @Query("SELECT * FROM demandas")
    suspend fun getAllSnapshot(): List<DemandaEntity>

    @Query("SELECT * FROM demandas WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DemandaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(demanda: DemandaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(demandas: List<DemandaEntity>)

    @Query("UPDATE demandas SET clienteId = NULL, propriedadeId = NULL WHERE clienteId = :clienteId")
    suspend fun desvincularCliente(clienteId: String)

    @Query("DELETE FROM demandas WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SyncOutboxDao {
    @Query("SELECT * FROM sync_outbox ORDER BY criadoEm ASC")
    fun observeAll(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox ORDER BY criadoEm ASC")
    suspend fun getAllSnapshot(): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE demandaId = :demandaId")
    suspend fun remove(demandaId: String)

    @Query("DELETE FROM sync_outbox")
    suspend fun clearAll()
}
