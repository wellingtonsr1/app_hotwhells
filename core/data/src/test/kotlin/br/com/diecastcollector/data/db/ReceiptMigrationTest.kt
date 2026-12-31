package br.com.diecastcollector.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T021 — migração 7→8 aditiva (SPEC 040, FR-002). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptMigrationTest {

    @get:Rule
    public val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    public fun migracaoV7ParaV8CriaTabelasDeComprovanteEPreservaDados() {
        helper.createDatabase(TEST_DB, 7).use { db ->
            db.execSQL(
                "INSERT INTO app_setting(key, value) VALUES ('guias.vistos', '1')",
            )
            db.execSQL(
                "INSERT INTO manufacturer(id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)",
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            8,
            true,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
        ).use { db ->
            val tables = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name LIKE 'negotiation_%' ORDER BY name",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
            assertThat(tables).containsAtLeast(
                "negotiation_snapshot",
                "negotiation_snapshot_item",
                "negotiation_receipt",
                "negotiation_receipt_revision",
            )
            val setting = db.query("SELECT value FROM app_setting WHERE key = 'guias.vistos'").use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            assertThat(setting).isEqualTo("1")
            val manufacturer = db.query("SELECT name FROM manufacturer WHERE id = 'm1'").use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            assertThat(manufacturer).isEqualTo("Mattel")
            // Nenhum comprovante pré-existente é inventado pela migração.
            val receipts = db.query("SELECT COUNT(*) FROM negotiation_receipt").use { c ->
                c.moveToFirst()
                c.getInt(0)
            }
            assertThat(receipts).isEqualTo(0)
        }
    }

    private companion object {
        const val TEST_DB: String = "receipt-migration-test.db"
    }
}
