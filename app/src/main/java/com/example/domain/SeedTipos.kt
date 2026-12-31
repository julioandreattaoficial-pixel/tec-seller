package com.example.domain

object SeedTipos {
    const val ID_BALCAO = "tipo_balcao"
    const val ID_ESTOQUE = "tipo_estoque"
    const val ID_DIGITAL = "tipo_digital"
    const val ID_ORCAMENTO = "tipo_orcamento"
    const val ID_NOTA_FATURAR = "tipo_nota_faturar"
    const val ID_ASSINATURA = "tipo_assinatura"
    const val ID_ENTREGA = "tipo_entrega"
    const val ID_INADIMPLENCIA = "tipo_inadimplencia"
    const val ID_SOLO_COLETAR = "tipo_solo_coletar"
    const val ID_SOLO_CALCULAR = "tipo_solo_calcular"
    const val ID_ADUBACAO = "tipo_adubacao"
    const val ID_PULVERIZACAO = "tipo_pulverizacao"
    const val ID_AVALIACAO_CAMPO = "tipo_avaliacao_campo"

    private val campoClienteObrigatorio = DefinicaoCampo(
        chave = "cliente",
        rotulo = "Cliente (nome)",
        tipoDado = TipoCampoExtra.CLIENTE,
        obrigatorio = true,
        dica = "Busque ou crie a ficha do cliente",
    )

    private val camposSolo = listOf(
        campoClienteObrigatorio,
        DefinicaoCampo(
            chave = "numeroAmostras",
            rotulo = "Nº de amostras",
            tipoDado = TipoCampoExtra.INTEIRO,
            obrigatorio = true,
            dica = "Ex: 12",
        ),
        DefinicaoCampo(
            chave = "dataColeta",
            rotulo = "Data da coleta",
            tipoDado = TipoCampoExtra.DATA,
            obrigatorio = true,
            dica = "DD/MM/AAAA",
        ),
        DefinicaoCampo(
            chave = "culturasEspacamentos",
            rotulo = "Cultura(s) e espaçamento (m)",
            tipoDado = TipoCampoExtra.CULTURAS_ESPACAMENTO,
            obrigatorio = true,
            dica = "Formato _,__ x _,__ (ex: 3,50 x 1,20)",
        ),
    )

    val predefinidos: List<TipoDemanda> = listOf(
        // INTERNAS (sem campos próprios além da descrição da tarefa)
        TipoDemanda(
            id = ID_BALCAO,
            nome = "Balcão",
            sigla = "BAL",
            categoria = CategoriaDemanda.INTERNA,
            corHex = 0xFFD97706,
            isPredefinido = true,
            ordemAtalho = 4,
            esquemaCampos = listOf(
                DefinicaoCampo(
                    chave = "descricaoTarefa",
                    rotulo = "Descrição da tarefa",
                    tipoDado = TipoCampoExtra.TEXTO_LONGO,
                    obrigatorio = true,
                    dica = "Ex: Organizar gôndola de foliares",
                )
            ),
        ),
        TipoDemanda(
            id = ID_ESTOQUE,
            nome = "Estoque",
            sigla = "EST",
            categoria = CategoriaDemanda.INTERNA,
            corHex = 0xFF334155,
            isPredefinido = true,
            esquemaCampos = listOf(
                DefinicaoCampo(
                    chave = "descricaoTarefa",
                    rotulo = "Descrição da tarefa",
                    tipoDado = TipoCampoExtra.TEXTO_LONGO,
                    obrigatorio = true,
                    dica = "Ex: Conferir lote de ureia no galpão 2",
                )
            ),
        ),
        TipoDemanda(
            id = ID_DIGITAL,
            nome = "Digital",
            sigla = "DIG",
            categoria = CategoriaDemanda.INTERNA,
            corHex = 0xFF4D7C0F,
            isPredefinido = true,
            esquemaCampos = listOf(
                DefinicaoCampo(
                    chave = "descricaoTarefa",
                    rotulo = "Descrição da tarefa",
                    tipoDado = TipoCampoExtra.TEXTO_LONGO,
                    obrigatorio = true,
                    dica = "Ex: Atualizar tabela de preços no WhatsApp",
                )
            ),
        ),

        // EXTERNAS
        TipoDemanda(
            id = ID_ORCAMENTO,
            nome = "Orçamento a fazer",
            sigla = "ORÇ",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF15803D,
            isPredefinido = true,
            ordemAtalho = 1,
            esquemaCampos = listOf(campoClienteObrigatorio),
        ),
        TipoDemanda(
            id = ID_NOTA_FATURAR,
            nome = "Nota a faturar",
            sigla = "NFE",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF1D4ED8,
            isPredefinido = true,
            ordemAtalho = 3,
            esquemaCampos = listOf(
                campoClienteObrigatorio,
                DefinicaoCampo(
                    chave = "produtos",
                    rotulo = "Produtos (item + quantidade)",
                    tipoDado = TipoCampoExtra.LISTA_PRODUTOS,
                    obrigatorio = true,
                    dica = "Adicione os insumos e quantidades",
                ),
                DefinicaoCampo(
                    chave = "condicaoPagamento",
                    rotulo = "Condição de pagamento (NNN)",
                    tipoDado = TipoCampoExtra.CONDICAO_PAGAMENTO,
                    obrigatorio = true,
                    dica = "3 dígitos numéricos (ex: 030, 045)",
                ),
            ),
        ),
        TipoDemanda(
            id = ID_ASSINATURA,
            nome = "Assinatura a coletar",
            sigla = "ASS",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFFBE185D,
            isPredefinido = true,
            esquemaCampos = listOf(
                campoClienteObrigatorio,
                DefinicaoCampo(
                    chave = "numeroOrcamento",
                    rotulo = "Nº do orçamento",
                    tipoDado = TipoCampoExtra.TEXTO,
                    obrigatorio = true,
                    dica = "Ex: 2026-0418",
                ),
            ),
        ),
        TipoDemanda(
            id = ID_ENTREGA,
            nome = "Entrega a fazer",
            sigla = "ENT",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFFC2410C,
            isPredefinido = true,
            ordemAtalho = 2,
            esquemaCampos = listOf(
                campoClienteObrigatorio,
                DefinicaoCampo(
                    chave = "lembrete01",
                    rotulo = "Lembrete 01",
                    tipoDado = TipoCampoExtra.LEMBRETE_DESTINATARIO,
                    obrigatorio = false,
                    dica = "Instrução para o entregador",
                    destinatarioFixo = "entregador",
                ),
                DefinicaoCampo(
                    chave = "lembrete02",
                    rotulo = "Lembrete 02",
                    tipoDado = TipoCampoExtra.LEMBRETE_DESTINATARIO,
                    obrigatorio = false,
                    dica = "Instrução para o superior",
                    destinatarioFixo = "superior",
                ),
            ),
        ),
        TipoDemanda(
            id = ID_INADIMPLENCIA,
            nome = "Inadimplência a cobrar",
            sigla = "COB",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFFB91C1C,
            isPredefinido = true,
            esquemaCampos = listOf(
                campoClienteObrigatorio,
                DefinicaoCampo(
                    chave = "localizacao",
                    rotulo = "Localização (Maps ou coordenadas)",
                    tipoDado = TipoCampoExtra.LOCALIZACAO,
                    obrigatorio = true,
                    dica = "Link do Maps ou -19.5321, -40.6311",
                ),
                DefinicaoCampo(
                    chave = "dataPrevistaCobranca",
                    rotulo = "Data prevista da cobrança",
                    tipoDado = TipoCampoExtra.DATA,
                    obrigatorio = true,
                    dica = "DD/MM/AAAA",
                ),
            ),
        ),
        TipoDemanda(
            id = ID_SOLO_COLETAR,
            nome = "Análise de Solo a Coletar",
            sigla = "SCOL",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF6D28D9,
            isPredefinido = true,
            esquemaCampos = camposSolo,
        ),
        TipoDemanda(
            id = ID_SOLO_CALCULAR,
            nome = "Análise de Solo a Calcular",
            sigla = "SCAL",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF4338CA,
            isPredefinido = true,
            esquemaCampos = camposSolo,
        ),
        TipoDemanda(
            id = ID_ADUBACAO,
            nome = "Recomendação de Adubação a fazer",
            sigla = "ADUB",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF047857,
            isPredefinido = true,
            esquemaCampos = camposSolo,
        ),
        TipoDemanda(
            id = ID_PULVERIZACAO,
            nome = "Recomendação de Pulverização a fazer",
            sigla = "PULV",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF0369A1,
            isPredefinido = true,
            esquemaCampos = listOf(
                campoClienteObrigatorio,
                DefinicaoCampo(
                    chave = "cultura",
                    rotulo = "Cultura",
                    tipoDado = TipoCampoExtra.TEXTO,
                    obrigatorio = true,
                    dica = "Ex: Café Conilon, Milho",
                ),
                DefinicaoCampo(
                    chave = "estagioCultura",
                    rotulo = "Estágio da cultura (opcional)",
                    tipoDado = TipoCampoExtra.TEXTO,
                    obrigatorio = false,
                    dica = "Ex: V4, chumbinho, floração",
                ),
            ),
        ),
        TipoDemanda(
            id = ID_AVALIACAO_CAMPO,
            nome = "Avaliação de Situação a Campo",
            sigla = "CAMP",
            categoria = CategoriaDemanda.EXTERNA,
            corHex = 0xFF0F766E,
            isPredefinido = true,
            esquemaCampos = listOf(
                campoClienteObrigatorio,
                DefinicaoCampo(
                    chave = "localizacao",
                    rotulo = "Localização (Maps ou coordenadas)",
                    tipoDado = TipoCampoExtra.LOCALIZACAO,
                    obrigatorio = true,
                    dica = "Link do Maps ou lat, lng",
                ),
                DefinicaoCampo(
                    chave = "situacaoDescrita",
                    rotulo = "Situação descrita",
                    tipoDado = TipoCampoExtra.TEXTO_LONGO,
                    obrigatorio = true,
                    dica = "Descreva a ocorrência observada",
                ),
                DefinicaoCampo(
                    chave = "acompanhanteAnalise",
                    rotulo = "Acompanhante da análise",
                    tipoDado = TipoCampoExtra.TEXTO,
                    obrigatorio = true,
                    dica = "Nome de quem acompanhará no campo",
                ),
            ),
        ),
    )
}
