package br.com.diecastcollector.data.db

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Tipos predefinidos de raridade (FR-3099; `data-model.md` §4 e §4.1).
 *
 * Idempotente: `INSERT OR IGNORE` com IDs estáveis, executado a cada abertura do banco.
 * Um tipo que o usuário desativou **não** é reativado pelo seed; um tipo renomeado
 * mantém o nome do usuário. Nenhum tipo é ligado a fabricante automaticamente.
 */
public object RaritySeed {

    private data class SeedType(
        val id: String,
        val code: String,
        val name: String,
        val family: String,
        val scope: String,
        val sortOrder: Int,
        val description: String,
        val features: String,
    )

    private val types: List<SeedType> = listOf(
        SeedType(
            "rarity-th", "TH", "Treasure Hunt (TH)", "TREASURE_HUNT", "VARIANT", 10,
            "Versão especial inserida na linha regular, com decoração e acabamento diferenciados.",
            "Marcador/logo TH na embalagem ou na base, decoração temática e rodas da linha regular.",
        ),
        SeedType(
            "rarity-sth", "STH", "Super Treasure Hunt (STH)", "TREASURE_HUNT", "VARIANT", 20,
            "Treasure Hunt de produção mais rara, com pintura e rodas superiores à versão regular.",
            "Pintura metálica/espectral, rodas especiais, marcação STH e diferenças em relação à variante comum.",
        ),
        SeedType(
            "rarity-chase", "CHASE", "Chase", "CHASE_SPECIAL", "VARIANT", 30,
            "Unidade rara e não anunciada dentro de uma série, com variação sutil em relação ao item regular.",
            "Diferença de cor, acabamento, rodas ou decoração não presente no item de catálogo; confirmação por fonte especializada.",
        ),
        SeedType(
            "rarity-limited", "LIMITED", "Edição limitada", "CHASE_SPECIAL", "VARIANT", 40,
            "Edição com produção declaradamente limitada ou numerada.",
            "Tiragem oficial, numeração, selo ou certificado do fabricante/distribuidor.",
        ),
        SeedType(
            "rarity-event", "EVENT", "Exclusividade de evento", "CHASE_SPECIAL", "VARIANT", 50,
            "Edição vendida ou distribuída exclusivamente em evento.",
            "Embalagem/adesivo do evento, catálogo do organizador e registro de distribuição no local.",
        ),
        SeedType(
            "rarity-store", "STORE", "Exclusividade de loja ou distribuidor", "CHASE_SPECIAL", "VARIANT", 60,
            "Edição exclusiva de loja, rede ou distribuidor.",
            "Embalagem com marca da loja, catálogo do distribuidor e tiragem restrita ao canal.",
        ),
        SeedType(
            "rarity-special", "SPECIAL", "Edição especial", "CHASE_SPECIAL", "VARIANT", 70,
            "Edição especial que não se enquadra nas demais famílias.",
            "Selo, série ou embalagem comemorativa; descrever o motivo no campo de características.",
        ),
        SeedType(
            "rarity-var-color", "VAR_COLOR", "Variante de cor", "VARIANT", "VARIANT", 80,
            "Variante com cor principal ou secundária diferente da versão de referência.",
            "Cor distinta documentada, com o mesmo molde e demais atributos.",
        ),
        SeedType(
            "rarity-var-paint", "VAR_PAINT", "Variante de pintura", "VARIANT", "VARIANT", 90,
            "Variante de esquema de pintura ou decoração.",
            "Padrão de pintura/tampos diferente, mantendo molde e rodas.",
        ),
        SeedType(
            "rarity-var-finish", "VAR_FINISH", "Variante de acabamento", "VARIANT", "VARIANT", 100,
            "Variante de acabamento (fosco, brilhante, metálico, cromado).",
            "Acabamento distinto da versão regular, observável em luz natural.",
        ),
        SeedType(
            "rarity-var-wheels", "VAR_WHEELS", "Variante de rodas", "VARIANT", "VARIANT", 110,
            "Variante de rodas.",
            "Tipo, cor ou tamanho de roda diferente da versão de referência.",
        ),
        SeedType(
            "rarity-var-components", "VAR_COMPONENTS", "Variante de componentes", "VARIANT", "VARIANT", 120,
            "Variante de componentes (base, vidros, interior, peças).",
            "Base ou componente distinto, com número de molde compatível.",
        ),
        SeedType(
            "rarity-var-packaging", "VAR_PACKAGING", "Variante de embalagem", "VARIANT", "VARIANT", 130,
            "Variante de embalagem (cartela, caixa, blister, arte).",
            "Arte, formato ou idioma de embalagem diferente para o mesmo item.",
        ),
        SeedType(
            "rarity-error-car", "ERROR_CAR", "Error Car", "OTHER", "EXEMPLAR", 140,
            "Unidade com erro de fabricação, montagem ou pintura.",
            "Peça faltante, montagem invertida, pintura falha ou decalque desalinhado; registrar no exemplar.",
        ),
        SeedType(
            "rarity-pre-production", "PRE_PRODUCTION", "Pré-produção/protótipo", "OTHER", "VARIANT", 150,
            "Protótipo, test shot ou amostra de pré-produção.",
            "Ausência de acabamento comercial, marcações de fábrica e proveniência documentada.",
        ),
        SeedType(
            "rarity-promotional", "PROMOTIONAL", "Modelo promocional", "OTHER", "VARIANT", 160,
            "Modelo promocional de marca, campanha ou brinde.",
            "Logotipo do promotor, embalagem promocional e distribuição fora do canal regular.",
        ),
        SeedType(
            "rarity-other", "OTHER", "Outra classificação", "OTHER", "VARIANT", 170,
            "Classificação especial definida pelo colecionador.",
            "Descrever a característica no próprio tipo e na classificação.",
        ),
    )

    /** Instala os tipos que faltam; nunca sobrescreve nome, estado ou edição do usuário. */
    public fun install(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        types.forEach { type ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO rarity_type
                    (id, code, name, family, target_scope, description, identifying_features,
                     is_system, is_active, sort_order, archived_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 1, 1, ?, NULL, ?, ?)
                """.trimIndent(),
                arrayOf(
                    type.id,
                    type.code,
                    type.name,
                    type.family,
                    type.scope,
                    type.description,
                    type.features,
                    type.sortOrder,
                    now,
                    now,
                ),
            )
        }
    }

    public val seededCount: Int get() = types.size
}
