package br.com.diecastcollector.data.db

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

/**
 * Definição única dos caminhos de imagem que o app considera referenciados.
 *
 * Origens:
 * - `photo.path`: a foto exibida do exemplar;
 * - `photo.original_path`: o original preservado quando a foto foi editada (FR-214/FR-225);
 * - `wishlist_item.photo_path`: a foto própria de um desejo (FR-060);
 * - `negotiation_snapshot_item.photo_snapshot_path`: foto congelada do snapshot (SPEC 040);
 * - `negotiation_receipt_revision.logo_snapshot_path`: logotipo congelado da revisão.
 *
 * O backup usa esta lista para incluir os arquivos no pacote, e a auditoria de
 * integridade usa a mesma lista para não acusar esses arquivos como órfãos.
 *
 * As duas últimas tabelas só entram quando existem no banco lido (backup antigo, schema 7).
 */
public object ReferencedImagePaths {

    private const val BASE: String =
        "SELECT path FROM photo WHERE path IS NOT NULL AND path <> ''" +
            " UNION SELECT original_path FROM photo" +
            " WHERE original_path IS NOT NULL AND original_path <> ''" +
            " UNION SELECT photo_path FROM wishlist_item" +
            " WHERE photo_path IS NOT NULL AND photo_path <> ''"

    private const val SNAPSHOT_PHOTOS: String =
        " UNION SELECT photo_snapshot_path FROM negotiation_snapshot_item" +
            " WHERE photo_snapshot_path IS NOT NULL AND photo_snapshot_path <> ''"

    private const val REVISION_LOGOS: String =
        " UNION SELECT logo_snapshot_path FROM negotiation_receipt_revision" +
            " WHERE logo_snapshot_path IS NOT NULL AND logo_snapshot_path <> ''"

    /** SQL completo para o schema atual (usado por `@Query` do Room). */
    public const val SQL: String = BASE + SNAPSHOT_PHOTOS + REVISION_LOGOS

    /** Lê os caminhos de um banco SQLite aberto diretamente, como o snapshot do backup. */
    public fun read(db: SQLiteDatabase): List<String> {
        val tables = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table'",
            null,
        ).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }
        val sql = buildString {
            append(BASE)
            if ("negotiation_snapshot_item" in tables) append(SNAPSHOT_PHOTOS)
            if ("negotiation_receipt_revision" in tables) append(REVISION_LOGOS)
        }
        return db.rawQuery(sql, null).use { cursor -> cursor.readPaths() }
    }

    private fun Cursor.readPaths(): List<String> = buildList {
        while (moveToNext()) add(getString(0))
    }
}
