package br.com.diecastcollector.data.db

import androidx.room.Room
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Harness de migração (T010, R.8).
 *
 * Nesta versão só existe o schema 1, mas o teste já faz o que importa:
 * - `MigrationTestHelper` cria o banco a partir de `schemas/1.json`, então **qualquer
 *   divergência entre entidades e schema exportado falha aqui**;
 * - o banco real do Room é aberto para conferir o que o `MigrationTestHelper` não executa:
 *   o callback (índice único parcial de `fingerprint`) e o `PRAGMA foreign_keys`.
 *
 * Nota que vale registrar: `MigrationTestHelper` cria tabelas direto do JSON e **não roda
 * callbacks** de `RoomDatabase` — por isso o índice parcial é verificado no banco real.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class MigrationTest {

    @get:Rule
    public val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    public fun schemaV1CriaTabelasDoModelo() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            val tables = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }

            val expected = listOf(
                "acquisition", "app_setting", "brand", "car_model", "collection",
                "collection_item", "color", "exemplar", "history_entry", "location",
                "manufacturer", "movement", "negotiation", "negotiation_event", "photo",
                "real_vehicle", "recognition_result", "series", "variant",
                "variant_secondary_color", "valuation", "wishlist_item",
            )
            assertThat(tables).containsAtLeastElementsIn(expected)
        }
    }

    /**
     * v1 → v2 (US7): tabela `duplicate_offer` e coluna `negotiation.received_exemplar_id`.
     * `runMigrationsAndValidate` compara o banco migrado com `2.json`: se a migração
     * esquecer uma coluna ou um índice, o teste falha aqui, não no aparelho do usuário.
     */
    @Test
    public fun migracaoV1ParaV2AcrescentaDisponibilidadeEExemplarRecebido() {
        helper.createDatabase(TEST_DB_V2, 1).close()

        helper.runMigrationsAndValidate(
            TEST_DB_V2,
            2,
            true,
            AppDatabase.MIGRATION_1_2,
        ).use { db ->
            val columns = db.query("PRAGMA table_info(negotiation)").use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(1))
                }
            }
            val tables = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'duplicate_offer'",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }

            assertThat(columns).contains("received_exemplar_id")
            assertThat(tables).containsExactly("duplicate_offer")
        }
    }

    /**
     * v2 → v3: coluna `wishlist_item.photo_path`, nula por padrão. O desejo que já existia
     * continua sem foto e a lista cai na foto do acervo, como antes.
     */
    @Test
    public fun migracaoV2ParaV3AcrescentaFotoDoDesejo() {
        helper.createDatabase(TEST_DB_V3, 2).use { db ->
            db.execSQL(
                "INSERT INTO wishlist_item (id, status, priority, created_at, updated_at) " +
                    "VALUES ('w1', 'WANTED', 2, 0, 0)",
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB_V3,
            3,
            true,
            AppDatabase.MIGRATION_2_3,
        ).use { db ->
            val columns = db.query("PRAGMA table_info(wishlist_item)").use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(1))
                }
            }
            val photo = db.query("SELECT photo_path FROM wishlist_item WHERE id = 'w1'").use { cursor ->
                if (cursor.moveToNext()) cursor.getString(0) else null
            }

            assertThat(columns).contains("photo_path")
            assertThat(photo).isNull()
        }
    }

    /**
     * v3 → v4: edição não destrutiva de fotografia. As três colunas são nulas e a foto que
     * já existia continua válida — ou seja, `path` segue sendo o arquivo exibido.
     */
    @Test
    public fun migracaoV3ParaV4AcrescentaCamposDeEdicao() {
        helper.createDatabase(TEST_DB_V4, 3).use { db ->
            db.execSQL(
                "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order) " +
                    "VALUES ('p1', 'e1', 'FRONT', 'images/e1/front.jpg', 'abc', 1, 0)",
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB_V4,
            4,
            true,
            AppDatabase.MIGRATION_3_4,
        ).use { db ->
            val columns = db.query("PRAGMA table_info(photo)").use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(1))
                }
            }
            val kept = db.query("SELECT path, original_path, edit_params, edited_at FROM photo WHERE id = 'p1'")
                .use { cursor ->
                    if (cursor.moveToNext()) {
                        listOf(cursor.getString(0), cursor.getString(1), cursor.getString(2), cursor.getString(3))
                    } else {
                        null
                    }
                }

            assertThat(columns).containsAtLeast("original_path", "edit_params", "edited_at")
            assertThat(kept).isNotNull()
            assertThat(kept!![0]).isEqualTo("images/e1/front.jpg")
            assertThat(kept[1]).isNull()
            assertThat(kept[2]).isNull()
            assertThat(kept[3]).isNull()
        }
    }

    /**
     * v4 → v5 (spec 021): as cinco tabelas de raridade entram sem tocar no acervo. O
     * `runMigrationsAndValidate` compara o banco migrado com `5.json`; o acervo existente
     * continua intacto e nenhuma classificação é inventada.
     */
    @Test
    public fun migracaoV4ParaV5AcrescentaTabelasDeRaridade() {
        helper.createDatabase(TEST_DB_V5, 4).use { db ->
            db.execSQL(
                "INSERT INTO manufacturer (id, name, created_at, updated_at) " +
                    "VALUES ('m1', 'Mattel', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                    "VALUES ('model1', 'm1', 'Twin Mill', '1:64', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                    "VALUES ('v1', 'model1', 'fp-v1', 0, 0)",
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB_V5,
            5,
            true,
            AppDatabase.MIGRATION_4_5,
        ).use { db ->
            val tables = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name LIKE 'rarity%' ORDER BY name",
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            val variants = db.query("SELECT COUNT(*) FROM variant").use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
            val classifications = db.query("SELECT COUNT(*) FROM rarity_classification").use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }

            assertThat(tables).containsExactly(
                "rarity_classification",
                "rarity_classification_photo",
                "rarity_source",
                "rarity_type",
                "rarity_type_manufacturer",
            )
            assertThat(variants).isEqualTo(1)
            assertThat(classifications).isEqualTo(0)
        }
    }

    /**
     * Regressão do aparelho: no banco real, `variant` tem o índice parcial criado pelo
     * callback e o Room o inclui na validação da migração. Sem removê-lo antes de validar,
     * a abertura falha com «Migration didn't properly handle: variant».
     * `createDatabase` do helper não roda callbacks, por isso o índice é criado à mão.
     */
    @Test
    public fun migracaoAceitaBancoRealComIndiceParcialDeFingerprint() {
        helper.createDatabase(TEST_DB_V2, 1).use { db ->
            db.execSQL(PARTIAL_INDEX_SQL)
        }

        helper.runMigrationsAndValidate(
            TEST_DB_V2,
            2,
            true,
            AppDatabase.MIGRATION_1_2,
        ).use { db ->
            val indexCount = db.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_variant_fingerprint_active'",
            ).use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }

            // Some daqui para a validação; o callback recria em `onOpen`.
            assertThat(indexCount).isEqualTo(0)
        }
    }

    /**
     * Garantia para migrações futuras: qualquer banco real na versão N tem o índice parcial
     * (o callback o criou na primeira abertura), então toda migração N → N+1 é executada aqui
     * com o índice presente no banco de partida. Uma migração que altere `variant` sem removê-lo
     * antes da validação falha neste teste, e não no aparelho do usuário.
     */
    @Test
    public fun cadaMigracaoAceitaBancoComIndiceParcialDeFingerprint() {
        for (migration in migrations.sortedBy { it.startVersion }) {
            val name = "migration-step-${migration.startVersion}-${migration.endVersion}.db"

            helper.createDatabase(name, migration.startVersion).use { db ->
                db.execSQL(PARTIAL_INDEX_SQL)
            }

            helper.runMigrationsAndValidate(
                name,
                migration.endVersion,
                true,
                migration,
            ).close()
        }
    }

    /**
     * Caminho real do aparelho: arquivo em v1 com o índice do callback, aberto pelo `Room`
     * com as migrações. Depois de migrar e validar, o callback precisa devolver o índice —
     * senão FR-040 (fingerprint único entre variantes ativas) fica sem efeito.
     */
    @Test
    public fun aberturaDoBancoMigradoRecriaIndiceParcial() {
        helper.createDatabase(MIGRATED_DB, 1).use { db ->
            db.execSQL(PARTIAL_INDEX_SQL)
        }

        val database = Room
            .databaseBuilder(
                InstrumentationRegistry.getInstrumentation().targetContext,
                AppDatabase::class.java,
                MIGRATED_DB,
            )
            .addMigrations(*migrations.toTypedArray())
            .addCallback(AppDatabase.CALLBACK)
            .build()
        try {
            val readable = database.openHelper.readableDatabase
            val indexSql = readable.query(
                "SELECT sql FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_variant_fingerprint_active'",
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getString(0) else null
            }
            assertThat(indexSql).contains("UNIQUE")
            assertThat(indexSql).contains("archived_at IS NULL")
        } finally {
            database.close()
        }
    }

    /**
     * A lista acima é escrita à mão; se uma versão nova entrar no `@Database` sem a migração
     * correspondente, este teste aponta a lacuna em vez de deixar o aparelho descobrir.
     */
    @Test
    public fun migracoesCobremTodasAsVersoesDoSchema() {
        // A anotação `@Database` não é retida em runtime; a versão vem de um banco novo.
        val currentVersion = openRuntimeDatabase().let { database ->
            try {
                database.openHelper.readableDatabase.version
            } finally {
                database.close()
            }
        }
        val steps = migrations.sortedBy { it.startVersion }

        assertThat(steps.first().startVersion).isEqualTo(1)
        assertThat(steps.last().endVersion).isEqualTo(currentVersion)
        steps.zipWithNext().forEach { (previous, next) ->
            assertThat(previous.endVersion).isEqualTo(next.startVersion)
        }
    }

    @Test
    public fun callbackCriaIndiceUnicoParcialDeFingerprint() {
        val database = openRuntimeDatabase()
        try {
            val indexSql = database.openHelper.readableDatabase.query(
                "SELECT sql FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_variant_fingerprint_active'",
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getString(0) else null
            }

            assertThat(indexSql).isNotNull()
            assertThat(indexSql).contains("archived_at IS NULL")
        } finally {
            database.close()
        }
    }

    @Test
    public fun foreignKeysSaoAplicadas() {
        val database = openRuntimeDatabase()
        try {
            val writable = database.openHelper.writableDatabase

            // Exemplar com variante inexistente precisa ser recusado pela FK.
            val failed = runCatching {
                writable.execSQL(
                    """
                    INSERT INTO exemplar
                        (id, variant_id, internal_code, condition, status, row_version, created_at, updated_at)
                    VALUES ('e1', 'variante-que-nao-existe', 'HW-0001', 'SEALED', 'OWNED', 0, 0, 0)
                    """.trimIndent(),
                )
            }.isFailure

            assertThat(failed).isTrue()
        } finally {
            database.close()
        }
    }

    /**
     * v5 → v6 (spec 038): tabelas de anúncio, com FKs CASCADE no anúncio, RESTRICT no
     * exemplar e SET NULL na foto. O schema `6.json` valida colunas e índices.
     */
    @Test
    public fun migracaoV5ParaV6AcrescentaTabelasDeAnuncio() {
        // Reproduz um banco v5 real: o callback deixou os índices parciais de raridade
        // (fora do schema exportado), que fariam a validação do Room falhar no upgrade.
        helper.createDatabase(TEST_DB_V6, 5).use { db ->
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_variant_type " +
                    "ON rarity_classification(variant_id, rarity_type_id) " +
                    "WHERE exemplar_id IS NULL",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_exemplar_type " +
                    "ON rarity_classification(exemplar_id, rarity_type_id) " +
                    "WHERE exemplar_id IS NOT NULL",
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB_V6,
            6,
            true,
            AppDatabase.MIGRATION_5_6,
        ).use { db ->
            val tables = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' " +
                    "AND name LIKE 'advertisement%' ORDER BY name",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
            assertThat(tables).containsExactly(
                "advertisement",
                "advertisement_item",
                "advertisement_payment",
            )

            val fks = db.query("PRAGMA foreign_key_list(advertisement_item)").use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(cursor.getString(2) + ":" + cursor.getString(6))
                    }
                }
            }
            assertThat(fks).containsExactly(
                "advertisement:CASCADE",
                "exemplar:RESTRICT",
                "photo:SET NULL",
            )
            val partialIndices = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' " +
                    "AND name IN ('index_rarity_variant_type', 'index_rarity_exemplar_type')",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
            assertThat(partialIndices).isEmpty()
        }
    }

    /**
     * v6 → v7 (SPEC 039): motivo, descrição, data/hora e vínculo de encerramento no
     * anúncio, mais a tabela append-only `advertisement_closure`. Anúncios antigos ficam
     * com os campos nulos (legado), sem motivo inventado. O schema `7.json` valida
     * colunas, tabela, FKs e índices.
     */
    @Test
    public fun migracaoV6ParaV7AcrescentaEncerramentoDeAnuncio() {
        helper.createDatabase(TEST_DB_V7, 6).use { db ->
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_variant_type " +
                "ON rarity_classification(variant_id, rarity_type_id) WHERE exemplar_id IS NULL")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_exemplar_type " +
                "ON rarity_classification(exemplar_id, rarity_type_id) WHERE exemplar_id IS NOT NULL")
            db.execSQL("INSERT INTO manufacturer (id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)")
            db.execSQL(
                "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                    "VALUES ('cm1', 'm1', 'Twin Mill', '1:64', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                    "VALUES ('v1', 'cm1', 'fp-v1', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, row_version, created_at, updated_at) " +
                    "VALUES ('e1', 'v1', 'HW-0001', 'LOOSE', 'OWNED', 0, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO advertisement (id, kind, status, template, format, price_mode, created_at, updated_at, row_version) " +
                    "VALUES ('ad-1', 'INDIVIDUAL', 'CLOSED', 'SPORT', 'VERTICAL', 'FIXED', 0, 0, 0)",
            )
        }

        helper.runMigrationsAndValidate(TEST_DB_V7, 7, true, AppDatabase.MIGRATION_6_7).use { db ->
            val columns = db.query("PRAGMA table_info(advertisement)").use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
            }
            val closureColumns = db.query("PRAGMA table_info(advertisement_closure)").use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
            }
            val legacy = db.query(
                "SELECT closure_reason, closure_description, closed_at, closed_negotiation_id " +
                    "FROM advertisement WHERE id = 'ad-1'",
            ).use { cursor ->
                if (cursor.moveToNext()) {
                    listOf(cursor.getString(0), cursor.getString(1), cursor.isNull(2), cursor.getString(3))
                } else {
                    null
                }
            }
            val closureFks = db.query("PRAGMA foreign_key_list(advertisement_closure)").use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(2) + ":" + cursor.getString(6)) }
            }
            val indices = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND name IN " +
                    "('index_advertisement_closed_negotiation_id', 'index_advertisement_closure_ad_id', " +
                    "'index_advertisement_closure_negotiation_id') ORDER BY name",
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            val partialIndices = db.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name IN " +
                    "('index_rarity_variant_type', 'index_rarity_exemplar_type')",
            ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }

            assertThat(columns).containsAtLeast(
                "closure_reason",
                "closure_description",
                "closed_at",
                "closed_negotiation_id",
            )
            assertThat(closureColumns).containsAtLeast(
                "id",
                "ad_id",
                "reason",
                "description",
                "closed_at",
                "negotiation_id",
            )
            assertThat(legacy).isNotNull()
            assertThat(legacy!![0]).isNull()
            assertThat(legacy[1]).isNull()
            assertThat(legacy[2] as Boolean).isTrue()
            assertThat(legacy[3]).isNull()
            assertThat(closureFks).containsExactly("advertisement:CASCADE", "negotiation:SET NULL")
            assertThat(indices).containsExactly(
                "index_advertisement_closure_ad_id",
                "index_advertisement_closure_negotiation_id",
                "index_advertisement_closed_negotiation_id",
            )
            // Saem antes da validação; o callback recria em onOpen.
            assertThat(partialIndices).isEqualTo(0)
        }
    }

    @Test
    public fun bancoV6RealAbreComIndicesParciaisDeRaridade() {
        helper.createDatabase(TEST_DB_V6_RUNTIME, 5).use { db ->
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_variant_type " +
                    "ON rarity_classification(variant_id, rarity_type_id) " +
                    "WHERE exemplar_id IS NULL",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_exemplar_type " +
                    "ON rarity_classification(exemplar_id, rarity_type_id) " +
                    "WHERE exemplar_id IS NOT NULL",
            )
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_V6_RUNTIME)
            .addMigrations(*migrations.toTypedArray())
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        try {
            database.openHelper.writableDatabase
            val partial = database.openHelper.readableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' " +
                    "AND name IN ('index_rarity_variant_type', 'index_rarity_exemplar_type') " +
                    "ORDER BY name",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
            assertThat(partial).containsExactly(
                "index_rarity_exemplar_type",
                "index_rarity_variant_type",
            ).inOrder()
        } finally {
            database.close()
        }
    }

    /**
     * v8 → v9 (SPEC 038): `advertisement.price_mode` anulável para anúncio só de troca.
     * Preserva linhas, preços, itens, pagamentos e vínculos; aceita nulo depois.
     */
    @Test
    public fun migracaoV8ParaV9PermitePriceModeNuloSemPerderDados() {
        helper.createDatabase(TEST_DB_V8, 8).use { db ->
            db.execSQL("INSERT INTO manufacturer (id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)")
            db.execSQL(
                "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                    "VALUES ('cm1', 'm1', 'Twin Mill', '1:64', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                    "VALUES ('v1', 'cm1', 'fp-v1', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, row_version, created_at, updated_at) " +
                    "VALUES ('e1', 'v1', 'HW-0001', 'LOOSE', 'OWNED', 0, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO advertisement (id, kind, status, template, format, price_mode, created_at, updated_at, row_version) " +
                    "VALUES ('ad-1', 'INDIVIDUAL', 'AVAILABLE', 'SPORT', 'VERTICAL', 'FIXED', 0, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO advertisement_item (id, ad_id, exemplar_id, unit_price_cents, quantity, sort_order) " +
                    "VALUES ('ai-1', 'ad-1', 'e1', 12000, 1, 0)",
            )
            db.execSQL(
                "INSERT INTO advertisement_payment (ad_id, method) VALUES ('ad-1', 'PIX')",
            )
        }

        helper.runMigrationsAndValidate(TEST_DB_V8, 9, true, AppDatabase.MIGRATION_8_9).use { db ->
            val priceModeNotNull = db.query("PRAGMA table_info(advertisement)").use { cursor ->
                var found: Int? = null
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "price_mode") {
                        found = cursor.getInt(3)
                    }
                }
                found
            }
            assertThat(priceModeNotNull).isEqualTo(0)

            val row = db.query(
                "SELECT price_mode, template FROM advertisement WHERE id = 'ad-1'",
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getString(0) to cursor.getString(1) else null
            }
            assertThat(row).isEqualTo("FIXED" to "SPORT")
            val itemCount = db.query("SELECT COUNT(*) FROM advertisement_item WHERE ad_id = 'ad-1'")
                .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
            val paymentCount = db.query("SELECT COUNT(*) FROM advertisement_payment WHERE ad_id = 'ad-1'")
                .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
            assertThat(itemCount).isEqualTo(1)
            assertThat(paymentCount).isEqualTo(1)

            db.execSQL(
                "INSERT INTO advertisement (id, kind, status, template, format, price_mode, created_at, updated_at, row_version) " +
                    "VALUES ('ad-2', 'INDIVIDUAL', 'AVAILABLE', 'SPORT', 'VERTICAL', NULL, 0, 0, 0)",
            )
            val stored = db.query("SELECT price_mode FROM advertisement WHERE id = 'ad-2'")
                .use { cursor ->
                    if (cursor.moveToNext()) cursor.isNull(0) else null
                }
            assertThat(stored).isTrue()
        }
    }

    private fun openRuntimeDatabase(): AppDatabase = Room
        .databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
            RUNTIME_DB,
        )
        .addCallback(AppDatabase.CALLBACK)
        .build()

    /** Toda migração registrada no banco; a ordem vem de `startVersion`. */
    private val migrations: List<Migration> =
        listOf(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
        )

    private companion object {
        const val TEST_DB = "migration-test.db"
        const val TEST_DB_V2 = "migration-v2-test.db"
        const val TEST_DB_V3 = "migration-v3-test.db"
        const val TEST_DB_V4 = "migration-v4-test.db"
        const val TEST_DB_V5 = "migration-v5-test.db"
        const val TEST_DB_V6 = "migration-v6-test.db"
        const val TEST_DB_V6_RUNTIME = "migration-v6-runtime-test.db"
        const val TEST_DB_V7 = "migration-v7-test.db"
        const val TEST_DB_V8 = "migration-v8-test.db"
        const val RUNTIME_DB = "runtime-test.db"
        const val MIGRATED_DB = "migrated-runtime-test.db"
        const val PARTIAL_INDEX_SQL =
            "CREATE UNIQUE INDEX IF NOT EXISTS index_variant_fingerprint_active " +
                "ON variant(fingerprint) WHERE archived_at IS NULL"
    }
}
