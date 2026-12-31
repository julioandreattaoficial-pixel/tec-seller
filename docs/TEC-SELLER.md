# Tec Seller — documentação técnica e funcional

> Base: código-fonte deste repositório.
> Tudo aqui foi lido no código. O que é inferência aparece marcado como **[inferido]**. Caminhos de arquivo são relativos a `app/src/main/java/com/example/`.

---

## 1. O que é

O Tec Seller é um app Android nativo, **offline-first e de um único dispositivo**, que serve de agenda de demandas para quem atua em balcão e campo numa revenda agropecuária (vendedor/consultor técnico). Ele junta quatro coisas:

1. **Agenda de demandas** com prazo, prioridade e lembretes (orçamento, nota a faturar, entrega, cobrança, análise de solo, recomendações etc.).
2. **Fichas de clientes** com várias propriedades, localidades reutilizáveis e uma **linha do tempo** técnica (eventos com tags, blocos de texto, tabelas e anexos).
3. **Automação agronômica**: ao registrar "Análise de Solo a Coletar", o app gera sozinho as demandas de cálculo e de recomendação de adubação, com datas calculadas.
4. **Notificações locais**, **backup JSON** e **envio unidirecional ao Google Agenda**.

Agenda de demandas de balcão agropecuário com calendário visual, fichas de clientes, automação de análise de solo, backup JSON e sincronização com Google Agenda.

O app foi gerado no **Google AI Studio**. O `applicationId` é `com.tecseller.app`. **Nenhum código usa Gemini ou Firebase**: as dependências estão comentadas e não há chave no `.env`.

---

## 2. Stack e arquitetura

| Item | Valor |
|---|---|
| Linguagem / UI | Kotlin 2.4.21 + Jetpack Compose (BOM 2024.09.00), Material 3 |
| Navegação | Navigation Compose 2.8.9 (5 rotas) |
| Persistência | Room 2.7.0 (SQLite, schema v5) + DataStore Preferences 1.1.7 |
| Rede | Retrofit 2.12 + OkHttp 4.10 + Moshi 1.15 (usados só na API do Google Calendar) |
| Imagens | Coil 2.7 |
| Build | AGP 9.1.1, Gradle 9.3.1, KSP 2.3.5, compileSdk 36.1, targetSdk 36, **minSdk 24 (Android 7.0)**, Java 11 |
| Testes | JUnit 4 + Robolectric 4.16 |

**Camadas** (MVVM simples, sem DI):

```
MainActivity (Compose, NavHost, FAB, PIN/FLAG_SECURE)
   └── MainViewModel (AndroidViewModel, StateFlow<TecSellerUiState> derivado com combine)
         ├── TecSellerRepository  ── Room DAOs (7 tabelas) + AnexoStorageManager (arquivos)
         │                    └── CalendarSyncManager ── GoogleCalendarApi (Retrofit)
         ├── SegurancaPrefs (DataStore: PIN, token Google, notificações)
         └── NotificacaoScheduler (AlarmManager) → NotificacaoAlarmReceiver / BootRescheduleReceiver
domain/  RegrasNegocio (funções puras), SeedTipos, Modelos, DataHoraSimples (aritmética própria de datas)
```

- Um único `ViewModel` concentra todo o estado da UI: demandas, tipos, clientes, localidades, eventos, tabelas, outbox, preferências e filtros. As listas filtradas e ordenadas são recalculadas a cada mudança.
- `DataSimples`/`HoraSimples` são tipos próprios: o app não usa `java.time`, por causa do minSdk 24 sem desugaring **[inferido]**.
- O layout se adapta à largura: a partir de 760 dp usa `NavigationRail` e painel duplo em Clientes; abaixo disso, `NavigationBar` inferior.

---

## 3. Telas e funções

Navegação inferior com 5 abas: **Agenda · Hoje · Clientes · Tipos · Config**. O FAB "Nova Demanda" aparece em Agenda e Hoje.

### 3.1 Agenda (`ui/screens/AgendaScreen.kt`)
- Calendário em modo **Mês** ou **Semana**, com navegação de período e botão "Hoje".
- Cada dia mostra as siglas e cores dos tipos com prazo naquele dia (com "+N" quando excede) e **pontinhos para lembretes ativos**.
- Tocar num dia filtra a lista por aquele prazo e abre o "Resumo do dia": demandas com prazo e lembretes do dia.
- **Busca** por cliente, tipo e observação. **Filtro de status** (abertas por padrão).
- **Ordenação**:
  - *Cronológica*: prazo → hora (com hora antes de sem hora) → prioridade → data de inclusão.
  - *Por urgência*: agrupada por semana (segunda a domingo) e, dentro dela, Urgente → Comum → Trivial.
  - Nos dois modos, as **atrasadas ficam fixas no topo**.
- Ações no card: concluir, cancelar, editar, excluir (com diálogo de confirmação) e abrir no app de agenda do aparelho (intent `ACTION_INSERT`, que funciona sem token Google).

### 3.2 Hoje (`HojeScreen.kt`)
- Resumo do dia em três blocos: **Atrasadas**, **Lembretes programados para hoje** e **Demandas com prazo hoje**.
- É o destino da notificação de resumo diário (extra `extra_destino_aba`).

### 3.3 Formulário de demanda (`DemandaFormSheet.kt` + `DemandaCamposEditor.kt`)
São três passos num diálogo:
1. **Categoria e Tipo**: Interna ou Externa, e um tipo dentro dela. Na criação aparecem **atalhos de balcão**, que são os tipos com `ordemAtalho ≤ 4`: Orçamento, Entrega, Nota a faturar e Balcão.
2. **Campos do tipo**: um formulário dinâmico montado pelo `esquemaCampos` do tipo (tabela na seção 4). Inclui seletor de cliente com busca, **criação rápida de ficha** e seleção de propriedade.
3. **Prazo, prioridade e lembretes**:
   - Data de início, prazo final (obrigatório) e hora (opcional).
   - Prioridade, "solicitada por" (lembra o último vendedor; padrão "Balcão"), status e observações.
   - **Lembretes regressivos**: de 0 a 5, com intervalo de 15 min, 30 min, 1 h, 2 h, 1 d, 3 d, 5 d ou 7 d. O padrão é 1 lembrete a 60 min. O lembrete n dispara `n × intervalo` antes do prazo; sem hora definida, a base é **09:00**.

Comportamentos automáticos:
- **Entrega a fazer**: ao escolher o tipo, preenche 2 lembretes a cada 1 dia e textos padrão para o entregador e o superior.
- **Inadimplência** e **Avaliação a campo**: ao escolher uma propriedade, copia a localização dela para o campo da demanda, se o campo estiver vazio.
- **Análise de Solo a Coletar** (só na criação): um card oferece "Criar também Análise a Calcular e Recomendação de Adubação" e mostra as datas calculadas (regra na seção 5).
- A validação é específica por tipo (seção 4). Para tipos customizados, valida apenas os campos marcados como obrigatórios.

### 3.4 Clientes (`ClientesScreen.kt`, `ClienteTimelineComponents.kt`, `TabelaTimelineComponents.kt`, `EventoTimelineDetalheDialog.kt`)
- Lista com busca por nome, propriedade ou localidade, **filtro por localidade** e contagem de demandas abertas por cliente.
- **Ficha**:
  - Nome/razão social e telefone/WhatsApp, ambos obrigatórios.
  - **Várias propriedades**, cada uma com nome, localidade reutilizável e coordenadas ou link do Maps.
  - Observações.
  - Botão de WhatsApp via `wa.me`, que assume DDI 55 se não houver `+`.
  - Botão "Abrir localização" (intent `geo:`).
- **Demandas por tipo**: contagem por tipo para o cliente.
- **Linha do tempo**, do mais recente para o mais antigo, que mistura três tipos de item:
  - demanda inserida;
  - demanda finalizada (com "Finalizar agora" e "Abrir demanda");
  - **evento manual**: título, data, **tags** (normalizadas, sem `#`, deduplicadas sem diferenciar maiúsculas, com sugestões das tags já usadas), resumo, **blocos de texto** com título, **tabelas** flexíveis (linhas e colunas livres) e **anexos** (foto, PDF, DOCX).
- **Filtro por tag** na linha do tempo. Com filtro ativo, só aparecem eventos manuais.
- **Visualização expandida** do evento: carrossel de fotos em HD com indicador `1/N`, tabelas completas e documentos que abrem por `FileProvider`.
- **Tabelas salvas**: uma tabela de evento pode ser salva na biblioteca ou inserida a partir dela. A inserção copia os dados de forma independente: alterar o modelo depois não afeta eventos antigos.
- Excluir um cliente apaga a ficha, os eventos e os arquivos anexados. As demandas são **desvinculadas, não apagadas**: o `clienteNomeCache` é mantido.

### 3.5 Tipos (`TiposScreen.kt`)
- Lista os tipos por categoria (Interna e Externa), cada um com sigla e cor.
- **Trocar a cor** de qualquer tipo, inclusive dos predefinidos.
- **Criar tipo customizado**: nome, sigla (até 4 letras), categoria, cor e campos extras com rótulo, obrigatoriedade e tipo de dado. Só cinco tipos de dado estão disponíveis: Texto, Texto longo, Número, Data e Cliente. Os valores ficam em `payload.extrasCustomizados[chave]`.
- **Não existe** edição de nome ou campos, desativação nem exclusão de tipos. O campo `ativo` existe no modelo, mas a UI não o expõe.

### 3.6 Config (`ConfigScreen.kt`)
- **Notificações**: liga/desliga alertas de lembrete e vencimento; resumo diário com horário (padrão 07:30) e dias da semana (padrão segunda a sábado); botão de teste.
- **Tabelas salvas**: CRUD da biblioteca de modelos.
- **Google Agenda (v1 unidirecional)**: e-mail (só referência), **token OAuth Bearer colado manualmente**, sincronização automática ao salvar, "remover evento ao concluir" (se desligado, marca o evento com `[CONCLUÍDA]`), botão "Sincronizar (N)" e "Desconectar".
- **Backup JSON**: exporta (via `CreateDocument`) e importa (via `OpenDocument`).
- **Segurança/LGPD**: PIN de 4 a 6 dígitos, opção "Ocultar clientes e inadimplência até digitar PIN" e "Bloquear agora".

---

## 4. Tipos de demanda predefinidos (`domain/SeedTipos.kt`)

| Sigla | Nome | Categoria | Campos obrigatórios | Atalho |
|---|---|---|---|---|
| BAL | Balcão | Interna | descrição da tarefa | 4 |
| EST | Estoque | Interna | descrição da tarefa | — |
| DIG | Digital | Interna | descrição da tarefa | — |
| ORÇ | Orçamento a fazer | Externa | cliente | 1 |
| NFE | Nota a faturar | Externa | cliente, produtos (item + qtd), condição de pagamento (3 dígitos, ex.: `030`) | 3 |
| ASS | Assinatura a coletar | Externa | cliente, nº do orçamento | — |
| ENT | Entrega a fazer | Externa | cliente; lembrete 01 (entregador) e lembrete 02 (superior) são opcionais | 2 |
| COB | Inadimplência a cobrar | Externa | cliente, localização (link do Maps ou `lat, lng`), data prevista da cobrança | — |
| SCOL | Análise de Solo a Coletar | Externa | cliente, nº de amostras, data da coleta, cultura(s) + espaçamento `_,__ x _,__` | — |
| SCAL | Análise de Solo a Calcular | Externa | igual a SCOL | — |
| ADUB | Recomendação de Adubação a fazer | Externa | igual a SCOL | — |
| PULV | Recomendação de Pulverização a fazer | Externa | cliente, cultura (estágio opcional) | — |
| CAMP | Avaliação de Situação a Campo | Externa | cliente, localização, situação descrita, acompanhante | — |

Validações de formato (`RegrasNegocio`):
- Condição de pagamento: `^\d{3}$`.
- Espaçamento: `^\d,\d{2}\s*x\s*\d,\d{2}$`. Na prática aceita até 9,99 m.
- Localização: coordenadas decimais ou URL de `maps.google.com`, `google.com/maps`, `maps.app.goo.gl` ou `goo.gl/maps`.

Os tipos-semente são inseridos na primeira execução e só reinseridos se a tabela tiver menos que 13 registros.

---

## 5. Regras de negócio relevantes (`domain/RegrasNegocio.kt`)

- **Cronograma pós-coleta de solo**:
  - Referência = data da coleta, ou hoje se a coleta já passou.
  - Se a referência cai na segunda ou terça, o início é a **quinta-feira da semana seguinte**. De quarta a domingo, é a **quinta-feira da semana subsequente** (pula uma semana).
  - Prazo final = início + 7 dias.
  - O app gera **duas** demandas (SCAL e ADUB), ambas com prioridade Comum, sem hora, copiando cliente, propriedade, payload e lembretes da original.
  - Coberto por 7 testes. Exemplo: coleta na terça 24/11/2026 → início 03/12, prazo 10/12.
- **Atraso**: só demandas abertas. Fica atrasada se o prazo é anterior a hoje, ou se é hoje e a hora já passou. Sem hora, só atrasa no dia seguinte.
- **Alertas**: para cada demanda aberta, gera os lembretes regressivos e um alerta de **vencimento** no prazo (às 09:00 se não houver hora). Só alertas futuros contam, com teto de **60 alarmes agendados**.
- **Resumo diário**: notificação com "X atrasada(s) • Y para hoje • Z lembrete(s)" no próximo horário e dia válidos.
- **Conclusão**: grava `concluidaEm`. Reabrir limpa o campo.

---

## 6. Modelo de dados e persistência

### 6.1 Room — `tec_seller.db`, versão 5, migrações 1→2→3→4→5 (sem `fallbackToDestructiveMigration`)

| Tabela | Conteúdo | Campos JSON embutidos |
|---|---|---|
| `localidades` | córrego/distrito, município, UF; deduplicada por `nome|município|UF` | — |
| `clientes` | nome, telefone, observações e campos legados da propriedade principal | `propriedadesJson` (lista de `PropriedadeCliente`) |
| `cliente_eventos_timeline` | eventos manuais por cliente, `dataIso` | `anexosJson`, `blocosTextoJson`, `tabelasJson`, `tagsJson` |
| `tabelas_salvas` | modelos de tabela | `colunasJson`, `linhasJson` |
| `tipos_demanda` | tipos predefinidos e custom, cor, `ordemAtalho` | `esquemaCamposJson` |
| `demandas` | categoria, tipo, cliente/propriedade (id + nome em cache), prioridade, datas ISO, hora `HH:mm`, status, lembretes, `googleEventId`, `syncStatus`, `syncErro` | `payloadJson` (`DadosEspecificosPayload`) |
| `sync_outbox` | fila de sync por demanda (`UPSERT`/`DELETE`, tentativas, último erro) | — |

Decisão de modelagem: os dados variáveis por tipo vivem num **payload JSON único** (`DadosEspecificosPayload`), com campos fixos para os tipos predefinidos e `extrasCustomizados: Map<String,String>` para os customizados. Isso simplifica o schema, mas impede consultas SQL por esses campos.

### 6.2 DataStore — `tec_seller_prefs`
PIN (hash SHA-256 com sal fixo), flag LGPD, último vendedor, timestamp do último backup, token e e-mail Google, auto-sync, remover ao concluir e configurações de notificação.

### 6.3 Arquivos
Os anexos são copiados para `filesDir/timeline_anexos/<uuid>.<ext>` e expostos por `FileProvider`. Quando um anexo sai de um evento, ou o evento/cliente é excluído, o arquivo é apagado.

### 6.4 Backup JSON (`data/BackupJsonManager.kt`, `schemaVersion = 4`)
- Exporta localidades, clientes, **apenas os tipos customizados**, demandas, eventos e tabelas salvas.
- A importação é um **merge last-write-wins** por `updatedAt`: o registro do arquivo substitui o local quando `updatedAt` é maior ou igual. Também aceita formatos legados (v2/v3).
- **Não inclui os arquivos anexados**, só os metadados com o caminho interno. Restaurar em outro aparelho deixa os anexos "ausentes".
- Não exporta as preferências nem as cores alteradas dos tipos predefinidos.

---

## 7. Integrações

### 7.1 Google Agenda (`sync/`)
- Fluxo **unidirecional** (app → agenda `primary`) via REST `calendar/v3`.
- Toda alteração de demanda entra no `sync_outbox`. A sincronização roda automaticamente ao salvar ou mudar o status (se o auto-sync estiver ligado e houver token) ou pelo botão em Config.
- **Idempotência**: cada evento leva a propriedade estendida privada `tecSellerDemandId=<id>`. Antes de inserir, o app procura um evento existente e faz `PATCH`; se receber 404/410, cria de novo.
- Formato do evento:
  - Título `[CONCLUÍDA] [Tipo] — Cliente`.
  - Descrição com todos os campos do payload.
  - Local resolvido em cascata (payload → propriedade → cliente).
  - Lembretes do tipo popup iguais aos regressivos do app.
  - Sem hora: evento de dia inteiro. Com hora: evento de 30 min.
- Demandas canceladas, ou concluídas com "remover" ligado, têm o evento apagado. Excluir uma demanda tenta apagar o evento remoto.
- **Autenticação: não há login Google.** O usuário cola manualmente um access token OAuth (escopo `calendar.events`). A própria tela admite que o OAuth automático não foi provisionado. Tokens de acesso Google expiram em cerca de 1 h e não há refresh token, então **na prática o sync só funciona logo depois de colar um token novo**. Ao receber 401, a fila para e as demandas ficam pendentes. O caminho alternativo que funciona sem token é o botão de agenda no card, que abre o app de calendário do aparelho preenchido.

### 7.2 Notificações (`notifications/`)
- Dois canais: `tec_seller_lembretes` e `tec_seller_resumo_diario`, ambos com importância alta.
- Usa `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP)`. É um **alarme inexato**: em Doze, o Android pode atrasar o disparo por vários minutos. O app não usa `setExactAndAllowWhileIdle` nem a permissão `SCHEDULE_EXACT_ALARM`.
- O reagendamento completo roda sempre que muda a "assinatura" das demandas abertas ou das preferências (observada no `MainViewModel`), no boot (`BOOT_COMPLETED`) e após atualização do app (`MY_PACKAGE_REPLACED`). Alarmes obsoletos são cancelados pelos request codes guardados em SharedPreferences.
- O app pede `POST_NOTIFICATIONS` no primeiro uso em Android 13+.

### 7.3 Intents externas
WhatsApp (`https://wa.me/55…`), mapas (`geo:0,0?q=`), app de calendário (`ACTION_INSERT`) e visualizador de anexos (`ACTION_VIEW` + `FileProvider`).

---

## 8. Segurança / LGPD

- Com PIN ativo e a proteção LGPD ligada:
  - a aba Clientes fica bloqueada;
  - Agenda e Hoje mostram "Cliente protegido (LGPD)" no lugar do nome;
  - a janela recebe `FLAG_SECURE`, que bloqueia screenshot e preview em recentes.
- O desbloqueio vale para a sessão do ViewModel. O botão de cadeado no topo bloqueia na hora.
- `allowBackup=false`: os dados não vão para o backup em nuvem do Android.
- Limitações:
  - O hash do PIN é SHA-256 com sal fixo. Com 4 a 6 dígitos (no máximo 10⁶ combinações), é quebrável em segundos por quem obtiver o arquivo de preferências. A proteção real vem da sandbox do Android.
  - O token Google fica em texto puro no DataStore.
  - O banco Room não é criptografado.
  - A proteção é só visual. O backup JSON exporta tudo sem pedir PIN **[verificado: `exportarBackupJsonString` não checa desbloqueio]**.

---

## 9. Build e distribuição

- Os passos de build estão no [README](../README.md). O Gradle vem pelo wrapper, e o configuration cache fica desligado porque, com ele, `processDebugNavigationResources` falha com NPE.
- O `debug.keystore` não vai para o Git; `scripts/criar-debug-keystore.sh` cria um. Um APK assinado com outra chave não atualiza o app instalado.
- O app usa um `applicationId` diferente do das versões feitas no AI Studio. O Android o instala ao lado da antiga, sem dados. Para migrar, exporte o backup JSON na antiga e importe na nova. Anexos, PIN, token Google e preferências não vão no backup.
- Release: exige `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD`. Minify desligado.
- Testes: `RegrasNegocioTest` (21 testes cobrindo cronograma de solo, validadores, ordenação, lembretes, WhatsApp, linha do tempo, resumo diário, datas, tags, tabelas e backup v3/v4) `ExampleRobolectricTest` (10 testes) e `MigracaoBackupTest` (3 testes: importação de backup anterior, vínculo com o Google Agenda e PIN).

---

## 10. Limitações e dívidas técnicas (para planejar o próximo passo)

| # | Ponto | Impacto | Confiança |
|---|---|---|---|
| 1 | Google Agenda depende de token colado à mão, sem refresh | Sync inutilizável no dia a dia | Alta |
| 2 | Dispositivo único: sem nuvem nem multiusuário; backup manual e sem anexos | Perda de dados ao trocar ou perder o aparelho; anexos não migram | Alta |
| 3 | Demandas importadas por backup ficam com `syncStatus = PENDENTE`, mas **não entram no `sync_outbox`** | Só sincronizam se forem editadas | Alta (lido em `importarBackupJson`) |
| 4 | Alarmes inexatos e teto de 60 | Lembretes podem atrasar; com muitas demandas, os alertas além do 60º só são agendados num reagendamento posterior | Alta |
| 5 | Tipos não podem ser editados, desativados ou excluídos; campos custom só em 5 tipos de dado | Erros de cadastro de tipo são permanentes | Alta |
| 6 | Payload JSON por demanda | Sem relatórios ou consultas SQL por produto, cultura ou valor | Alta |
| 7 | Sem valores monetários (produtos só têm item + qtd) | O app não serve para pipeline de vendas ou faturamento | Alta |
| 8 | Um único ViewModel recalcula todo o estado a cada mudança | Pode ficar lento com milhares de registros | Média **[inferido]** |
| 9 | Segurança (PIN fraco, token e DB sem criptografia, export sem PIN) | Risco baixo no uso pessoal, inadequado para dados de terceiros em escala | Alta |
| 10 | Resíduos do AI Studio (pacote `com.example`) | Só organização interna; não aparece para o usuário | Alta |
