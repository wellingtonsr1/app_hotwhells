package br.com.diecastcollector.data.db

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

/**
 * Definição única dos caminhos de imagem que o app considera referenciados.
 *
 * Há três origens, todas usadas de propósito:
 * - `photo.path`: a foto exibida do exemplar;
 * - `photo.original_path`: o original preservado quando a foto foi editada (FR-214/FR-225);
 * - `wishlist_item.photo_path`: a foto própria de um desejo (FR-060).
 *
 * O backup usa esta lista para incluir os arquivos no pacote, e a auditoria de
 * integridade usa a mesma lista para não acusar esses arquivos como órfãos. Ler a
 * regra de um lugar só evita que backup e auditoria divirjam quando surgir outra
 * origem de imagem.
 */
public object ReferencedImagePaths {

    public const val SQL: String =
        "SELECT path FROM photo WHERE path IS NOT NULL AND path <> ''" +
            " UNION SELECT original_path FROM photo" +
            " WHERE original_path IS NOT NULL AND original_path <> ''" +
            " UNION SELECT photo_path FROM wishlist_item" +
            " WHERE photo_path IS NOT NULL AND photo_path <> ''"

    /** Lê os caminhos de um banco SQLite aberto diretamente, como o snapshot do backup. */
    public fun read(db: SQLiteDatabase): List<String> = db.rawQuery(SQL, null).use { cursor ->
        cursor.readPaths()
    }

    private fun Cursor.readPaths(): List<String> = buildList {
        while (moveToNext()) add(getString(0))
    }
}
