package br.com.diecastcollector.data.importexport


/** Resultado da validação de uma linha, com os problemas encontrados e a marca de duplicata. */
public data class ImportRowResult(
    val line: Int,
    val values: Map<String, String>,
    val problems: List<ImportProblem>,
    val duplicate: Boolean,
) {
    public val isValid: Boolean get() = problems.isEmpty()
    public val isInvalid: Boolean get() = problems.isNotEmpty()
}

/**
 * Estimativa das entidades auxiliares que a importação criaria (FR-624).
 *
 * Calculada sem gravar, por simulação da resolução sobre o catálogo atual. Base limpa ⇒
 * igual às contagens de `ImportApplyResult`; entidade existente e ativa não é contada.
 */
public data class ImportCreationEstimate(
    val manufacturers: Int = 0,
    val models: Int = 0,
    val variants: Int = 0,
    val colors: Int = 0,
    val series: Int = 0,
    val collections: Int = 0,
    val brands: Int = 0,
    val realVehicles: Int = 0,
    val locations: Int = 0,
) {
    /** Alguma entidade seria criada? A tela só mostra as linhas quando há o que contar. */
    public val isEmpty: Boolean
        get() = manufacturers == 0 && models == 0 && variants == 0 && colors == 0 &&
            series == 0 && collections == 0 && brands == 0 && realVehicles == 0 &&
            locations == 0
}

/**
 * Pré-visualização da importação (fases 1–5 do contrato, SC-006).
 *
 * Nada é gravado: o pipeline lê, valida e classifica as linhas para que a tela mostre os
 * totais e o relatório de erros antes de qualquer confirmação (FR-136).
 */
public data class ImportPreview(
    val totalRows: Int,
    val validRows: Int,
    val invalidRows: Int,
    val duplicateRows: Int,
    val unknownColumns: List<String>,
    val rows: List<ImportRowResult>,
    val creationEstimate: ImportCreationEstimate = ImportCreationEstimate(),
) {
    public val problems: List<ImportProblem> get() = rows.flatMap { it.problems }

    /** As 20 primeiras linhas, para a pré-visualização da tela. */
    public val firstRows: List<ImportRowResult> get() = rows.take(20)

    public fun errorReportCsv(): String = ImportErrorReport.toCsv(problems)
}

/**
 * Pipeline de leitura + validação da importação por CSV (T111/T113/T114).
 *
 * Cobre as fases de leitura, parse, validação, detecção de duplicata e pré-visualização do
 * contrato. A aplicação transacional no banco (fase 7) fica fora deste objeto: a tela confirma
 * a pré-visualização antes de gravar.
 */
public object CsvImportPipeline {

    private val KNOWN_COLUMNS: Set<String> = setOf(
        "fabricante", "marca", "modelo", "veiculo_real", "ano_veiculo_real", "escala", "serie",
        "colecao", "ano_lancamento", "numero_colecao", "codigo_fabricante", "cor_principal",
        "cores_secundarias", "tipo_carroceria", "material", "rodas", "base", "decoracao",
        "condicao", "condicao_embalagem", "codigo_interno", "data_aquisicao", "preco", "frete",
        "desconto", "moeda", "loja", "vendedor", "localizacao", "observacoes",
    ) + RarityImportFormat.COLUMNS

    // Rótulos em pt-BR e os códigos do domínio: o CSV exportado traz o código (`SEALED`),
    // então aceitar os dois vocabulários mantém o arquivo do app reimportável.
    private val CONDITIONS: Set<String> = setOf(
        "lacrado", "solto", "danificado", "restaurado", "incompleto",
        "sealed", "loose", "damaged", "restored", "incomplete",
    )
    private val PACKAGING: Set<String> =
        setOf("lacrada", "aberta", "danificada", "sem embalagem")

    private const val MAX_NAME_LENGTH = 120
    private const val MAX_NOTES_LENGTH = 2000

    /**
     * Lê e valida o CSV. [existingInternalCodes] permite classificar como duplicata um
     * `codigo_interno` que já existe no banco; códigos repetidos dentro do próprio arquivo
     * também contam como duplicata.
     */
    public fun preview(
        text: String,
        existingInternalCodes: Set<String> = emptySet(),
    ): ImportPreview {
        val document = CsvReader.read(text)
        val unknownColumns = document.headers.filter { it.isNotEmpty() && it !in KNOWN_COLUMNS }
        val seenCodes = HashSet<String>()

        val results = document.rows.map { row ->
            validateRow(row, existingInternalCodes, seenCodes)
        }

        return ImportPreview(
            totalRows = results.size,
            validRows = results.count { it.isValid },
            invalidRows = results.count { it.isInvalid },
            duplicateRows = results.count { it.duplicate },
            unknownColumns = unknownColumns,
            rows = results,
        )
    }

    private fun validateRow(
        row: CsvRow,
        existingInternalCodes: Set<String>,
        seenCodes: MutableSet<String>,
    ): ImportRowResult {
        // Colunas desconhecidas são avisadas na pré-visualização e ignoradas aqui (contrato).
        val values = row.values.filterKeys { it in KNOWN_COLUMNS }
        val problems = ArrayList<ImportProblem>()

        fun problem(field: String, code: ImportErrorCode, message: String, value: String = values[field].orEmpty()) {
            problems += ImportProblem(row.lineNumber, field, code, message, value)
        }

        if (values["fabricante"].isNullOrBlank()) {
            problem("fabricante", ImportErrorCode.MANDATORY_EMPTY, "Campo obrigatório vazio")
        }
        if (values["modelo"].isNullOrBlank()) {
            problem("modelo", ImportErrorCode.MANDATORY_EMPTY, "Campo obrigatório vazio")
        }

        listOf("fabricante", "marca", "modelo", "serie", "colecao").forEach { field ->
            val raw = values[field]
            if (!raw.isNullOrBlank() && raw.trim().length > MAX_NAME_LENGTH) {
                problem(field, ImportErrorCode.TEXT_TOO_LONG, "Texto acima de $MAX_NAME_LENGTH caracteres")
            }
        }
        values["observacoes"]?.let { raw ->
            if (raw.length > MAX_NOTES_LENGTH) {
                problem("observacoes", ImportErrorCode.TEXT_TOO_LONG, "Texto acima de $MAX_NOTES_LENGTH caracteres")
            }
        }

        values["ano_veiculo_real"]?.takeIf { it.isNotBlank() }?.let { raw ->
            val year = raw.trim().toIntOrNull()
            when {
                year == null -> problem("ano_veiculo_real", ImportErrorCode.INVALID_NUMBER, "Número inválido")
                year !in 1900..2100 -> problem(
                    "ano_veiculo_real",
                    ImportErrorCode.ENUM_OUT_OF_DOMAIN,
                    "Ano fora de 1900–2100",
                )
            }
        }
        values["ano_lancamento"]?.takeIf { it.isNotBlank() }?.let { raw ->
            if (raw.trim().toIntOrNull() == null) {
                problem("ano_lancamento", ImportErrorCode.INVALID_NUMBER, "Número inválido")
            }
        }

        listOf("preco", "frete", "desconto").forEach { field ->
            values[field]?.takeIf { it.isNotBlank() }?.let { raw ->
                val amount = parseDecimal(raw)
                when {
                    amount == null -> problem(field, ImportErrorCode.INVALID_NUMBER, "Número inválido")
                    amount < 0.0 -> problem(field, ImportErrorCode.NEGATIVE_MONEY, "Valor monetário negativo")
                }
            }
        }

        values["data_aquisicao"]?.takeIf { it.isNotBlank() }?.let { raw ->
            if (ImportValueParsers.parseDate(raw) == null) {
                problem("data_aquisicao", ImportErrorCode.INVALID_DATE, "Data inválida")
            }
        }

        // E009 (D-03): aquisição sem data não tem onde ser gravada; recusar é explícito,
        // inventar a data violaria I.9 e ignorar os valores seria a perda silenciosa.
        val acquisitionData = listOf("preco", "frete", "desconto", "loja", "vendedor", "moeda")
            .any { !values[it].isNullOrBlank() }
        if (acquisitionData && values["data_aquisicao"].isNullOrBlank()) {
            problem(
                "data_aquisicao",
                ImportErrorCode.INCOMPLETE_ACQUISITION,
                "Informe a data de aquisição quando houver preço, frete, desconto, loja, " +
                    "vendedor ou moeda.",
            )
        }

        // E010 (D-04): veículo real é "marca + modelo" no contrato; uma palavra ou um ano
        // órfão não formam veículo real e seriam descartados em silêncio.
        val realVehicle = values["veiculo_real"]?.trim().orEmpty()
        val realVehicleWords = realVehicle.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val realVehicleYear = values["ano_veiculo_real"]?.trim().orEmpty()
        if ((realVehicle.isNotEmpty() && realVehicleWords.size < 2) ||
            (realVehicleYear.isNotEmpty() && realVehicle.isEmpty())
        ) {
            problem(
                "veiculo_real",
                ImportErrorCode.INCOMPLETE_REAL_VEHICLE,
                "Informe o veículo real como marca e modelo (ex.: Nissan Skyline) para usar o ano.",
            )
        }

        values["condicao"]?.takeIf { it.isNotBlank() }?.let { raw ->
            if (raw.trim().lowercase() !in CONDITIONS) {
                problem("condicao", ImportErrorCode.ENUM_OUT_OF_DOMAIN, "Valor fora do domínio")
            }
        }
        values["condicao_embalagem"]?.takeIf { it.isNotBlank() }?.let { raw ->
            if (raw.trim().lowercase() !in PACKAGING) {
                problem("condicao_embalagem", ImportErrorCode.ENUM_OUT_OF_DOMAIN, "Valor fora do domínio")
            }
        }

        values["localizacao"]?.takeIf { it.isNotBlank() }?.let { raw ->
            val levels = raw.split('>').map { it.trim() }
            if (levels.any { it.isEmpty() }) {
                problem("localizacao", ImportErrorCode.INVALID_LOCATION_HIERARCHY, "Hierarquia inválida (use > entre níveis)")
            }
        }

        // Spec 021: formato de raridade (situação, fonte, confirmação). A existência do
        // tipo depende do banco e é validada em `CsvImportService`.
        problems += RarityImportFormat.problems(row.lineNumber, values)

        var duplicate = false
        val internalCode = values["codigo_interno"]?.trim().orEmpty()
        if (internalCode.isNotEmpty()) {
            val alreadyExists = internalCode in existingInternalCodes
            val repeatedInFile = !seenCodes.add(internalCode)
            if (alreadyExists || repeatedInFile) {
                duplicate = true
                problem(
                    "codigo_interno",
                    ImportErrorCode.DUPLICATE,
                    "Código interno duplicado",
                    internalCode,
                )
            }
        }

        return ImportRowResult(
            line = row.lineNumber,
            values = values,
            problems = problems,
            duplicate = duplicate,
        )
    }

    private fun parseDecimal(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()
}
