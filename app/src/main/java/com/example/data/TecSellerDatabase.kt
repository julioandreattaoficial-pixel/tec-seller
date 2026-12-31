package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LocalidadeEntity::class,
        ClienteEntity::class,
        EventoTimelineEntity::class,
        TabelaSalvaEntity::class,
        TipoDemandaEntity::class,
        DemandaEntity::class,
        SyncOutboxEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class TecSellerDatabase : RoomDatabase() {
    abstract fun localidadeDao(): LocalidadeDao
    abstract fun clienteDao(): ClienteDao
    abstract fun eventoTimelineDao(): EventoTimelineDao
    abstract fun tabelaSalvaDao(): TabelaSalvaDao
    abstract fun tipoDemandaDao(): TipoDemandaDao
    abstract fun demandaDao(): DemandaDao
    abstract fun syncOutboxDao(): SyncOutboxDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `localidades` (
                        `id` TEXT NOT NULL,
                        `nomeLocalidade` TEXT NOT NULL,
                        `municipio` TEXT NOT NULL,
                        `estado` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `clientes_v2` (
                        `id` TEXT NOT NULL,
                        `nome` TEXT NOT NULL,
                        `telefone` TEXT NOT NULL,
                        `propriedade` TEXT NOT NULL,
                        `localidadeId` TEXT,
                        `localidadeCache` TEXT NOT NULL,
                        `localizacao` TEXT NOT NULL,
                        `observacoes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `clientes_v2` (
                        `id`, `nome`, `telefone`, `propriedade`, `localidadeId`, `localidadeCache`,
                        `localizacao`, `observacoes`, `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `nome`, `telefone`, `propriedadeLocalidade`, NULL, '',
                        `localizacao`, `observacoes`, `createdAt`, `updatedAt`
                    FROM `clientes`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `clientes`")
                db.execSQL("ALTER TABLE `clientes_v2` RENAME TO `clientes`")

                db.execSQL("ALTER TABLE `demandas` ADD COLUMN `concluidaEm` INTEGER")
                db.execSQL("UPDATE `demandas` SET `concluidaEm` = `updatedAt` WHERE `status` = 'CONCLUIDA'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cliente_eventos_timeline` (
                        `id` TEXT NOT NULL,
                        `clienteId` TEXT NOT NULL,
                        `titulo` TEXT NOT NULL,
                        `dataIso` TEXT NOT NULL,
                        `observacao` TEXT NOT NULL,
                        `anexosJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_clientes_localidadeId` ON `clientes` (`localidadeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_clientes_nome` ON `clientes` (`nome`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cliente_eventos_timeline_clienteId` ON `cliente_eventos_timeline` (`clienteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cliente_eventos_timeline_dataIso` ON `cliente_eventos_timeline` (`dataIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_demandas_clienteId` ON `demandas` (`clienteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_demandas_prazoFinalDataIso` ON `demandas` (`prazoFinalDataIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_demandas_status` ON `demandas` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_demandas_tipoId` ON `demandas` (`tipoId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cliente_eventos_timeline` ADD COLUMN `blocosTextoJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `cliente_eventos_timeline` ADD COLUMN `tabelasJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `cliente_eventos_timeline` ADD COLUMN `tagsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tabelas_salvas` (
                        `id` TEXT NOT NULL,
                        `nome` TEXT NOT NULL,
                        `colunasJson` TEXT NOT NULL,
                        `linhasJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tabelas_salvas_nome` ON `tabelas_salvas` (`nome`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `clientes` ADD COLUMN `propriedadesJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `demandas` ADD COLUMN `propriedadeId` TEXT")
                db.execSQL("ALTER TABLE `demandas` ADD COLUMN `propriedadeNomeCache` TEXT")
            }
        }

        @Volatile
        private var INSTANCE: TecSellerDatabase? = null

        fun getInstance(context: Context): TecSellerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TecSellerDatabase::class.java,
                    "tec_seller.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
