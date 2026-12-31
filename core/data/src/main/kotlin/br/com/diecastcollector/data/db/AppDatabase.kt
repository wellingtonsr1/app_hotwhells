package br.com.diecastcollector.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.diecastcollector.data.db.dao.AcquisitionDao
import br.com.diecastcollector.data.db.dao.AdvertisementDao
import br.com.diecastcollector.data.db.dao.AppSettingDao
import br.com.diecastcollector.data.db.dao.BrandDao
import br.com.diecastcollector.data.db.dao.CarModelDao
import br.com.diecastcollector.data.db.dao.CollectionDao
import br.com.diecastcollector.data.db.dao.CollectionItemDao
import br.com.diecastcollector.data.db.dao.ColorDao
import br.com.diecastcollector.data.db.dao.DashboardDao
import br.com.diecastcollector.data.db.dao.DataControlDao
import br.com.diecastcollector.data.db.dao.DuplicateDao
import br.com.diecastcollector.data.db.dao.ExemplarDao
import br.com.diecastcollector.data.db.dao.FichaDao
import br.com.diecastcollector.data.db.dao.FinanceDao
import br.com.diecastcollector.data.db.dao.HistoryDao
import br.com.diecastcollector.data.db.dao.LocationDao
import br.com.diecastcollector.data.db.dao.ManufacturerDao
import br.com.diecastcollector.data.db.dao.MovementDao
import br.com.diecastcollector.data.db.dao.NegotiationDao
import br.com.diecastcollector.data.db.dao.NegotiationEventDao
import br.com.diecastcollector.data.db.dao.PhotoDao
import br.com.diecastcollector.data.db.dao.ReceiptDao
import br.com.diecastcollector.data.db.dao.RealVehicleDao
import br.com.diecastcollector.data.db.dao.RecognitionResultDao
import br.com.diecastcollector.data.db.dao.ReportDao
import br.com.diecastcollector.data.db.dao.SearchDao
import br.com.diecastcollector.data.db.dao.SearchIndexDao
import br.com.diecastcollector.data.db.dao.SeriesDao
import br.com.diecastcollector.data.db.dao.ShowcaseDao
import br.com.diecastcollector.data.db.dao.ValuationDao
import br.com.diecastcollector.data.db.dao.VariantDao
import br.com.diecastcollector.data.db.dao.VariantSecondaryColorDao
import br.com.diecastcollector.data.db.dao.WishlistDao
import br.com.diecastcollector.data.db.entity.AcquisitionEntity
import br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.AppSettingEntity
import br.com.diecastcollector.data.db.entity.BrandEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.CollectionEntity
import br.com.diecastcollector.data.db.entity.CollectionItemEntity
import br.com.diecastcollector.data.db.entity.ColorEntity
import br.com.diecastcollector.data.db.entity.DuplicateOfferEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.HistoryEntryEntity
import br.com.diecastcollector.data.db.entity.LocationEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.MovementEntity
import br.com.diecastcollector.data.db.entity.NegotiationEntity
import br.com.diecastcollector.data.db.entity.NegotiationEventEntity
import br.com.diecastcollector.data.db.entity.NegotiationReceiptEntity
import br.com.diecastcollector.data.db.entity.NegotiationReceiptRevisionEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotItemEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.dao.RarityDao
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationPhotoEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.RarityTypeEntity
import br.com.diecastcollector.data.db.entity.RarityTypeManufacturerEntity
import br.com.diecastcollector.data.db.entity.RealVehicleEntity
import br.com.diecastcollector.data.db.entity.RecognitionResultEntity
import br.com.diecastcollector.data.db.entity.SearchIndexEntity
import br.com.diecastcollector.data.db.entity.SeriesEntity
import br.com.diecastcollector.data.db.entity.ValuationEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.db.entity.VariantSecondaryColorEntity
import br.com.diecastcollector.data.db.entity.WishlistItemEntity

/**
 * Banco local, versão 4, com todas as tabelas de `data-model.md`.
 *
 * A v2 acrescenta `duplicate_offer` (disponibilidade para troca/venda, FR-066–FR-067)
 * e `negotiation.received_exemplar_id` (exemplar recebido na troca, FR-071).
 * A v3 acrescenta a foto do item de desejo. A v4 acrescenta a edição não destrutiva de
 * fotografia (`original_path`, `edit_params`, `edited_at`) — tudo nulo por padrão.
 * A v5 acrescenta as cinco tabelas de classificação de raridade (spec 021).
 * A v6 acrescenta as três tabelas de anúncio (spec 038): `advertisement`,
 * `advertisement_item` e `advertisement_payment`.
 * A v7 (SPEC 039) acrescenta colunas de encerramento em `advertisement` e a tabela
 * append-only `advertisement_closure`; tudo aditivo, sem backfill.
 * A v8 (SPEC 040) acrescenta as quatro tabelas de comprovante: `negotiation_snapshot`,
 * `negotiation_snapshot_item`, `negotiation_receipt` e `negotiation_receipt_revision`.
 * A v9 (SPEC 038) torna `advertisement.price_mode` anulável para anúncios só de troca.
 *
 * Regras que valem para toda abertura:
 * - `PRAGMA foreign_keys = ON` — sem isso o SQLite ignora as FKs declaradas (Art. I.5);
 * - índice único **parcial** de `variant.fingerprint`, que o `@Index` do Room não
 *   representa e que é o que efetiva FR-040: variantes ativas não se repetem, mas
 *   arquivar uma variante libera o fingerprint para uso legítimo.
 *
 * `exportSchema = true`: o JSON em `core/data/schemas/` é revisado em cada alteração (R.8).
 * Migração destrutiva é proibida — falha de migração aborta e preserva o banco.
 */
@Database(
    entities = [
        ManufacturerEntity::class,
        BrandEntity::class,
        RealVehicleEntity::class,
        ColorEntity::class,
        CarModelEntity::class,
        SeriesEntity::class,
        VariantEntity::class,
        VariantSecondaryColorEntity::class,
        ExemplarEntity::class,
        PhotoEntity::class,
        LocationEntity::class,
        MovementEntity::class,
        AcquisitionEntity::class,
        ValuationEntity::class,
        CollectionEntity::class,
        CollectionItemEntity::class,
        WishlistItemEntity::class,
        NegotiationEntity::class,
        NegotiationEventEntity::class,
        RecognitionResultEntity::class,
        HistoryEntryEntity::class,
        AppSettingEntity::class,
        SearchIndexEntity::class,
        DuplicateOfferEntity::class,
        RarityTypeEntity::class,
        RarityTypeManufacturerEntity::class,
        RarityClassificationEntity::class,
        RaritySourceEntity::class,
        RarityClassificationPhotoEntity::class,
        AdvertisementEntity::class,
        AdvertisementItemEntity::class,
        AdvertisementPaymentEntity::class,
        AdvertisementClosureEntity::class,
        NegotiationSnapshotEntity::class,
        NegotiationSnapshotItemEntity::class,
        NegotiationReceiptEntity::class,
        NegotiationReceiptRevisionEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
public abstract class AppDatabase : RoomDatabase() {

    public abstract fun manufacturerDao(): ManufacturerDao

    public abstract fun brandDao(): BrandDao

    public abstract fun realVehicleDao(): RealVehicleDao

    public abstract fun colorDao(): ColorDao

    public abstract fun carModelDao(): CarModelDao

    public abstract fun seriesDao(): SeriesDao

    public abstract fun variantDao(): VariantDao

    public abstract fun variantSecondaryColorDao(): VariantSecondaryColorDao

    public abstract fun exemplarDao(): ExemplarDao

    public abstract fun photoDao(): PhotoDao

    public abstract fun locationDao(): LocationDao

    public abstract fun movementDao(): MovementDao

    public abstract fun acquisitionDao(): AcquisitionDao

    public abstract fun valuationDao(): ValuationDao

    public abstract fun collectionDao(): CollectionDao

    public abstract fun collectionItemDao(): CollectionItemDao

    public abstract fun wishlistDao(): WishlistDao

    public abstract fun negotiationDao(): NegotiationDao

    public abstract fun negotiationEventDao(): NegotiationEventDao

    public abstract fun duplicateDao(): DuplicateDao

    public abstract fun recognitionResultDao(): RecognitionResultDao

    public abstract fun historyDao(): HistoryDao

    public abstract fun appSettingDao(): AppSettingDao

    public abstract fun searchIndexDao(): SearchIndexDao

    /** Busca do acervo; só leitura (FR-114–FR-122). */
    public abstract fun searchDao(): SearchDao

    /** Só leitura agregada: o painel não grava nada (FR-001–FR-011). */
    public abstract fun dashboardDao(): DashboardDao

    /** Só leitura agregada: o financeiro não grava nada (FR-077–FR-081). */
    public abstract fun financeDao(): FinanceDao

    /** Contagens do que a exclusão total vai apagar (T146). */
    public abstract fun dataControlDao(): DataControlDao

    /** Tipos e classificações de raridade (FR-3060–FR-3101). */
    public abstract fun rarityDao(): RarityDao

    /** População somente leitura dos relatórios avançados (spec 025, FR-6329). */
    public abstract fun reportDao(): ReportDao

    /** Leitura da vitrine (spec 036): somente leitura, sem tabela nova. */
    public abstract fun showcaseDao(): ShowcaseDao

    /** Leitura da ficha do exemplar (spec 037): somente leitura, sem tabela nova. */
    public abstract fun fichaDao(): FichaDao

    /** Anúncios comerciais (spec 038): nunca escreve no acervo. */
    public abstract fun advertisementDao(): AdvertisementDao

    /** Comprovantes de negociação (SPEC 040). */
    public abstract fun receiptDao(): ReceiptDao

    public companion object {
        public const val DATABASE_NAME: String = "diecast.db"
        public const val VERSION: Int = 9

        /**
         * v1 → v2: nova tabela de disponibilidade e o vínculo do exemplar recebido.
         * Nada é destruído; as colunas novas são nulas por padrão.
         *
         * `index_variant_fingerprint_active` é criado pelo callback, não pelo `@Entity`, e
         * por isso não aparece no schema exportado. O Room lê **todos** os índices da tabela
         * ao validar a migração, então um banco real (que tem o índice) falharia mesmo com a
         * migração correta. Ele é removido antes da validação e recriado em `CALLBACK.onOpen`;
         * toda migração futura que altere `variant` precisa repetir esse par.
         */
        public val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `duplicate_offer` (
                        `id` TEXT NOT NULL,
                        `exemplar_id` TEXT NOT NULL,
                        `availability` TEXT NOT NULL,
                        `condition` TEXT,
                        `asking_price_cents` INTEGER,
                        `notes` TEXT,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`exemplar_id`) REFERENCES `exemplar`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_duplicate_offer_exemplar_id` ON `duplicate_offer` (`exemplar_id`)",
                )
                db.execSQL(
                    "ALTER TABLE `negotiation` ADD COLUMN `received_exemplar_id` TEXT " +
                        "REFERENCES `exemplar`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "`index_negotiation_received_exemplar_id` ON `negotiation` (`received_exemplar_id`)",
                )
            }
        }

        /**
         * v2 → v3: foto própria do desejo, para quem procura um carro que ainda não tem.
         * Nula por padrão; a lista continua caindo na foto de um exemplar do mesmo alvo.
         *
         * O índice parcial de `variant` não está no schema exportado e o Room valida a
         * tabela inteira depois da migração; ele sai antes da validação e volta no callback.
         */
        public val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL("ALTER TABLE `wishlist_item` ADD COLUMN `photo_path` TEXT")
            }
        }

        /**
         * v3 → v4: edição não destrutiva de fotografia (FR-214–FR-217).
         *
         * Colunas novas são nulas: fotos existentes continuam válidas e passam a tratar o
         * próprio `path` como original na primeira edição. Nada é reescrito.
         *
         * Como em 1→2 e 2→3, o índice parcial de `variant` sai antes da validação do Room
         * e volta no callback de abertura.
         */
        public val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL("ALTER TABLE `photo` ADD COLUMN `original_path` TEXT")
                db.execSQL("ALTER TABLE `photo` ADD COLUMN `edit_params` TEXT")
                db.execSQL("ALTER TABLE `photo` ADD COLUMN `edited_at` INTEGER")
            }
        }


        /**
         * v4 → v5: tabelas de raridade (spec 021). Tudo aditivo: nenhuma coluna de tabela
         * existente muda e nenhuma variante é reescrita. O seed dos 17 tipos roda no
         * callback de abertura, não aqui, para ser idempotente a cada abertura.
         *
         * Como nas migrações anteriores, o índice parcial de `variant` sai antes da
         * validação do Room e volta no callback.
         */
        public val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rarity_type` (" +
                        "`id` TEXT NOT NULL, `code` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`family` TEXT NOT NULL, `target_scope` TEXT NOT NULL, " +
                        "`description` TEXT, `identifying_features` TEXT, " +
                        "`is_system` INTEGER NOT NULL, `is_active` INTEGER NOT NULL, " +
                        "`sort_order` INTEGER NOT NULL, `archived_at` INTEGER, " +
                        "`created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_rarity_type_code` " +
                        "ON `rarity_type` (`code`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_rarity_type_family_sort_order` " +
                        "ON `rarity_type` (`family`, `sort_order`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rarity_type_manufacturer` (" +
                        "`rarity_type_id` TEXT NOT NULL, `manufacturer_id` TEXT NOT NULL, " +
                        "PRIMARY KEY(`rarity_type_id`, `manufacturer_id`), " +
                        "FOREIGN KEY(`rarity_type_id`) REFERENCES `rarity_type`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`manufacturer_id`) REFERENCES `manufacturer`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_rarity_type_manufacturer_manufacturer_id` " +
                        "ON `rarity_type_manufacturer` (`manufacturer_id`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rarity_classification` (" +
                        "`id` TEXT NOT NULL, `rarity_type_id` TEXT NOT NULL, " +
                        "`variant_id` TEXT NOT NULL, `exemplar_id` TEXT, `status` TEXT NOT NULL, " +
                        "`edition_name` TEXT, `series_id` TEXT, `year` INTEGER, " +
                        "`manufacturer_id` TEXT, `edition_code` TEXT, " +
                        "`production_quantity` INTEGER, `region` TEXT, `event_name` TEXT, " +
                        "`store_name` TEXT, `special_features` TEXT, `notes` TEXT, " +
                        "`created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`rarity_type_id`) REFERENCES `rarity_type`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`variant_id`) REFERENCES `variant`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`exemplar_id`) REFERENCES `exemplar`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`series_id`) REFERENCES `series`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`manufacturer_id`) REFERENCES `manufacturer`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT)",
                )
                listOf(
                    "index_rarity_classification_variant_id` ON `rarity_classification` (`variant_id`",
                    "index_rarity_classification_exemplar_id` ON `rarity_classification` (`exemplar_id`",
                    "index_rarity_classification_rarity_type_id` ON `rarity_classification` (`rarity_type_id`",
                    "index_rarity_classification_status` ON `rarity_classification` (`status`",
                    "index_rarity_classification_series_id` ON `rarity_classification` (`series_id`",
                    "index_rarity_classification_manufacturer_id` ON `rarity_classification` (`manufacturer_id`",
                ).forEach { index ->
                    db.execSQL("CREATE INDEX IF NOT EXISTS `$index)")
                }
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rarity_source` (" +
                        "`id` TEXT NOT NULL, `classification_id` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, `title` TEXT NOT NULL, `reference` TEXT, " +
                        "`consulted_at` INTEGER, `notes` TEXT, `created_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`classification_id`) REFERENCES `rarity_classification`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_rarity_source_classification_id` " +
                        "ON `rarity_source` (`classification_id`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rarity_classification_photo` (" +
                        "`classification_id` TEXT NOT NULL, `photo_id` TEXT NOT NULL, " +
                        "`caption` TEXT, `sort_order` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`classification_id`, `photo_id`), " +
                        "FOREIGN KEY(`classification_id`) REFERENCES `rarity_classification`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`photo_id`) REFERENCES `photo`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_rarity_classification_photo_photo_id` " +
                        "ON `rarity_classification_photo` (`photo_id`)",
                )
            }
        }

        /**
         * v5 → v6: tabelas de anúncio (spec 038). Aditivo: nenhuma coluna ou linha existente
         * muda. O índice parcial de `variant` sai antes da validação e volta no callback,
         * como nas migrações anteriores.
         */
        public val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                // Índices parciais de raridade não existem no schema do Room: saem antes da
                // validação da migração e voltam em `CALLBACK.onOpen`.
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_variant_type`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_exemplar_type`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `advertisement` (" +
                        "`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL DEFAULT 'AVAILABLE', " +
                        "`template` TEXT NOT NULL, " +
                        "`format` TEXT NOT NULL DEFAULT 'VERTICAL', " +
                        "`promo_text` TEXT, `price_mode` TEXT NOT NULL, " +
                        "`batch_price_cents` INTEGER, `payment_condition` TEXT, " +
                        "`payment_condition_text` TEXT, `payment_other_text` TEXT, " +
                        "`pickup_phrase` TEXT, `pickup_city` TEXT, `pickup_state` TEXT, " +
                        "`pickup_neighborhood` TEXT, `pickup_reference` TEXT, " +
                        "`contact_enabled` INTEGER NOT NULL DEFAULT 0, " +
                        "`contact_text` TEXT, `created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "`row_version` INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_status` " +
                        "ON `advertisement` (`status`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_updated_at` " +
                        "ON `advertisement` (`updated_at`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `advertisement_item` (" +
                        "`id` TEXT NOT NULL, `ad_id` TEXT NOT NULL, " +
                        "`exemplar_id` TEXT NOT NULL, `photo_id` TEXT, " +
                        "`unit_price_cents` INTEGER, " +
                        "`quantity` INTEGER NOT NULL DEFAULT 1, " +
                        "`sort_order` INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`ad_id`) REFERENCES `advertisement`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`exemplar_id`) REFERENCES `exemplar`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`photo_id`) REFERENCES `photo`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_advertisement_item_ad_id_exemplar_id` " +
                        "ON `advertisement_item` (`ad_id`, `exemplar_id`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_item_exemplar_id` " +
                        "ON `advertisement_item` (`exemplar_id`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_item_photo_id` " +
                        "ON `advertisement_item` (`photo_id`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `advertisement_payment` (" +
                        "`ad_id` TEXT NOT NULL, `method` TEXT NOT NULL, " +
                        "PRIMARY KEY(`ad_id`, `method`), " +
                        "FOREIGN KEY(`ad_id`) REFERENCES `advertisement`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
            }
        }

        /**
         * v6 → v7 (SPEC 039): motivo, descrição, data/hora e vínculo de encerramento no
         * anúncio, mais o histórico append-only `advertisement_closure`. Nenhum backfill:
         * os anúncios existentes ficam com os campos nulos (legado).
         */
        public val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_variant_type`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_exemplar_type`")
                db.execSQL("ALTER TABLE `advertisement` ADD COLUMN `closure_reason` TEXT")
                db.execSQL("ALTER TABLE `advertisement` ADD COLUMN `closure_description` TEXT")
                db.execSQL("ALTER TABLE `advertisement` ADD COLUMN `closed_at` INTEGER")
                db.execSQL(
                    "ALTER TABLE `advertisement` ADD COLUMN `closed_negotiation_id` TEXT " +
                        "REFERENCES `negotiation`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_closed_negotiation_id` " +
                        "ON `advertisement` (`closed_negotiation_id`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `advertisement_closure` (" +
                        "`id` TEXT NOT NULL, `ad_id` TEXT NOT NULL, `reason` TEXT, " +
                        "`description` TEXT, `closed_at` INTEGER, `negotiation_id` TEXT, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`ad_id`) REFERENCES `advertisement`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`negotiation_id`) REFERENCES `negotiation`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_closure_ad_id` " +
                        "ON `advertisement_closure` (`ad_id`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_closure_negotiation_id` " +
                        "ON `advertisement_closure` (`negotiation_id`)",
                )
            }
        }

        /**
         * v7 → v8 (SPEC 040): tabelas de comprovante. Aditivo: nenhuma coluna ou linha
         * existente muda; sem backfill de snapshots antigos (legado é capturado na 1ª emissão).
         */
        public val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_variant_type`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_exemplar_type`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `negotiation_snapshot` (" +
                        "`negotiation_id` TEXT NOT NULL, `source` TEXT NOT NULL, " +
                        "`captured_at` INTEGER NOT NULL, `negotiation_type` TEXT NOT NULL, " +
                        "`negotiation_status` TEXT NOT NULL, `started_at` INTEGER NOT NULL, " +
                        "`closed_at` INTEGER NOT NULL, `counterparty` TEXT, `channel` TEXT, " +
                        "`amount_cents` INTEGER, `currency` TEXT, `notes` TEXT, " +
                        "`delivered_exemplar_id` TEXT, `received_exemplar_id` TEXT, " +
                        "`row_version` INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(`negotiation_id`), " +
                        "FOREIGN KEY(`negotiation_id`) REFERENCES `negotiation`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `negotiation_snapshot_item` (" +
                        "`id` TEXT NOT NULL, `negotiation_id` TEXT NOT NULL, " +
                        "`role` TEXT NOT NULL, `sort_order` INTEGER NOT NULL, " +
                        "`exemplar_id` TEXT, `internal_code` TEXT, `model_name` TEXT, " +
                        "`manufacturer_name` TEXT, `series_name` TEXT, `scale` TEXT, " +
                        "`manufacturer_code` TEXT, `color_name` TEXT, `variant_name` TEXT, " +
                        "`condition` TEXT, `quantity` INTEGER NOT NULL DEFAULT 1, " +
                        "`estimated_value_cents` INTEGER, `estimated_value_date` TEXT, " +
                        "`notes` TEXT, `photo_snapshot_path` TEXT, `photo_sha256` TEXT, " +
                        "`photo_unavailable` INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`negotiation_id`) REFERENCES `negotiation_snapshot`(`negotiation_id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_negotiation_snapshot_item_negotiation_id_role_sort_order` " +
                        "ON `negotiation_snapshot_item` (`negotiation_id`, `role`, `sort_order`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `negotiation_receipt` (" +
                        "`id` TEXT NOT NULL, `negotiation_id` TEXT NOT NULL, " +
                        "`display_code` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "`current_revision` INTEGER NOT NULL DEFAULT 1, " +
                        "`row_version` INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`negotiation_id`) REFERENCES `negotiation`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_negotiation_receipt_negotiation_id` ON `negotiation_receipt` (`negotiation_id`)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_negotiation_receipt_display_code` ON `negotiation_receipt` (`display_code`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `negotiation_receipt_revision` (" +
                        "`id` TEXT NOT NULL, `request_id` TEXT NOT NULL, `receipt_id` TEXT NOT NULL, " +
                        "`revision_number` INTEGER NOT NULL, `issued_at` INTEGER NOT NULL, " +
                        "`format` TEXT NOT NULL, `snapshot_source` TEXT NOT NULL, " +
                        "`include_photos` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_values` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_participants` INTEGER NOT NULL DEFAULT 0, " +
                        "`include_notes` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_manufacturer_code` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_series` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_scale` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_color` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_variant` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_condition` INTEGER NOT NULL DEFAULT 1, " +
                        "`include_app_branding` INTEGER NOT NULL DEFAULT 1, " +
                        "`display_name` TEXT, `collection_name` TEXT, `alias` TEXT, " +
                        "`logo_snapshot_path` TEXT, `logo_sha256` TEXT, `content_hash` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`receipt_id`) REFERENCES `negotiation_receipt`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_negotiation_receipt_revision_receipt_id_revision_number` " +
                        "ON `negotiation_receipt_revision` (`receipt_id`, `revision_number`)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_negotiation_receipt_revision_request_id` " +
                        "ON `negotiation_receipt_revision` (`request_id`)",
                )
            }
        }

        /**
         * v8 → v9 (SPEC 038): `advertisement.price_mode` passa a aceitar nulo para
         * representar anúncio exclusivamente de troca (preço e condição não aplicáveis).
         * Recriação não destrutiva da tabela: todas as linhas, preços, vínculos e o
         * histórico são copiados sem alteração; as FKs são diferidas até o commit.
         */
        public val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Índices criados pelo callback não existem no schema exportado; saem
                // antes da validação e voltam em CALLBACK.onOpen.
                db.execSQL("DROP INDEX IF EXISTS `index_variant_fingerprint_active`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_variant_type`")
                db.execSQL("DROP INDEX IF EXISTS `index_rarity_exemplar_type`")
                db.execSQL("PRAGMA defer_foreign_keys = ON")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `advertisement_new` (" +
                        "`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL DEFAULT 'AVAILABLE', `template` TEXT NOT NULL, " +
                        "`format` TEXT NOT NULL DEFAULT 'VERTICAL', `promo_text` TEXT, " +
                        "`price_mode` TEXT, `batch_price_cents` INTEGER, " +
                        "`payment_condition` TEXT, `payment_condition_text` TEXT, " +
                        "`payment_other_text` TEXT, `pickup_phrase` TEXT, `pickup_city` TEXT, " +
                        "`pickup_state` TEXT, `pickup_neighborhood` TEXT, " +
                        "`pickup_reference` TEXT, " +
                        "`contact_enabled` INTEGER NOT NULL DEFAULT 0, `contact_text` TEXT, " +
                        "`created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                        "`row_version` INTEGER NOT NULL DEFAULT 0, `closure_reason` TEXT, " +
                        "`closure_description` TEXT, `closed_at` INTEGER, " +
                        "`closed_negotiation_id` TEXT, PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`closed_negotiation_id`) REFERENCES `negotiation`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL)",
                )
                db.execSQL(
                    "INSERT INTO `advertisement_new` (" +
                        "`id`, `kind`, `status`, `template`, `format`, `promo_text`, " +
                        "`price_mode`, `batch_price_cents`, `payment_condition`, " +
                        "`payment_condition_text`, `payment_other_text`, `pickup_phrase`, " +
                        "`pickup_city`, `pickup_state`, `pickup_neighborhood`, " +
                        "`pickup_reference`, `contact_enabled`, `contact_text`, `created_at`, " +
                        "`updated_at`, `row_version`, `closure_reason`, `closure_description`, " +
                        "`closed_at`, `closed_negotiation_id`) " +
                        "SELECT " +
                        "`id`, `kind`, `status`, `template`, `format`, `promo_text`, " +
                        "`price_mode`, `batch_price_cents`, `payment_condition`, " +
                        "`payment_condition_text`, `payment_other_text`, `pickup_phrase`, " +
                        "`pickup_city`, `pickup_state`, `pickup_neighborhood`, " +
                        "`pickup_reference`, `contact_enabled`, `contact_text`, `created_at`, " +
                        "`updated_at`, `row_version`, `closure_reason`, `closure_description`, " +
                        "`closed_at`, `closed_negotiation_id` FROM `advertisement`",
                )
                db.execSQL("DROP TABLE `advertisement`")
                db.execSQL("ALTER TABLE `advertisement_new` RENAME TO `advertisement`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_status` " +
                        "ON `advertisement` (`status`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_updated_at` " +
                        "ON `advertisement` (`updated_at`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_advertisement_closed_negotiation_id` " +
                        "ON `advertisement` (`closed_negotiation_id`)",
                )
            }
        }

        /** Executado em toda abertura; `onCreate` roda só na criação do arquivo. */
        public val CALLBACK: Callback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                db.execSQL("PRAGMA foreign_keys = ON")
                // Recriado aqui, e não só em `onCreate`: a validação de migração exige que o
                // índice parcial não exista, então ele precisa voltar depois dela.
                createPartialFingerprintIndex(db)
                createPartialRarityIndexes(db)
                // Tipos predefinidos; INSERT OR IGNORE preserva nome e estado do usuário.
                RaritySeed.install(db)
                // Índice de busca auto-mantido; só verifica/instala se o marcador mudar (FR-114–FR-122).
                SearchIndexSync.install(db)
            }

            override fun onCreate(db: SupportSQLiteDatabase) {
                createPartialFingerprintIndex(db)
                createPartialRarityIndexes(db)
                RaritySeed.install(db)
            }
        }

        private fun createPartialFingerprintIndex(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "index_variant_fingerprint_active " +
                    "ON variant(fingerprint) WHERE archived_at IS NULL",
            )
        }

        /**
         * Unicidade por tipo e alvo (I-R3): um índice para classificação de variante, outro
         * para a de exemplar. São parciais e por isso não aparecem no schema exportado.
         */
        private fun createPartialRarityIndexes(db: SupportSQLiteDatabase) {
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
    }
}
