# Tec Seller

Agenda de demandas para consultor técnico e vendedor de revenda agropecuária. App Android nativo, offline, com os dados guardados só no aparelho.

## O que faz

- **Agenda** mensal e semanal, com prazo, prioridade e até 5 lembretes por demanda
- **Hoje**: atrasadas, lembretes e prazos do dia
- **Clientes** com várias propriedades e linha do tempo técnica (textos, tabelas, fotos, PDF e DOCX)
- **13 tipos de demanda** prontos, como orçamento, entrega, cobrança e análise de solo, além de tipos personalizados
- **Análise de solo**: a coleta pode gerar as demandas de cálculo e de recomendação de adubação, com datas calculadas
- **Backup em JSON**, notificações locais e bloqueio por PIN

A descrição completa, com o modelo de dados e as limitações, está em [docs/TEC-SELLER.md](docs/TEC-SELLER.md).

## Tecnologia

Kotlin, Jetpack Compose (Material 3), Room, DataStore, Retrofit e Moshi. Android 7.0 (API 24) ou superior.

## Como compilar

Requisitos: JDK 21 e Android SDK com `platforms;android-36.1` e `build-tools;36.0.0`. O Gradle vem pelo wrapper.

```bash
export ANDROID_HOME=/caminho/do/android-sdk   # ou sdk.dir em local.properties
./scripts/criar-debug-keystore.sh             # só na primeira vez
./gradlew assembleDebug
```

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`. No Windows, rode o script pelo Git Bash e use `gradlew.bat`.

Testes:

```bash
./gradlew testDebugUnitTest
```

### Assinatura

O Android só atualiza um app instalado se o APK novo tiver a mesma assinatura. Se a assinatura mudar, é preciso desinstalar, e isso apaga os dados locais. Exporte o backup JSON antes; ele não inclui fotos nem anexos.

- **Vindo da versão do AI Studio**: este app tem outro identificador e instala ao lado do antigo, vazio. Exporte o backup JSON no antigo e importe aqui antes de desinstalá-lo.
- **Debug**: usa `debug.keystore` na raiz, que fica fora do Git. Guarde uma cópia.
- **Release**: usa as variáveis `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD`, com o alias `upload`.

## Integração contínua

A cada push na `main` e a cada pull request, o [workflow Android](.github/workflows/android.yml) roda os testes, compila o APK e o publica como artefato da execução. Para que esses APKs atualizem uns aos outros, cadastre a chave no segredo `DEBUG_KEYSTORE_BASE64` do repositório:

```bash
base64 -w0 debug.keystore   # no macOS: base64 -i debug.keystore
```

## Estrutura

```
app/src/main/java/com/example/
├── data/            banco Room, repositório, backup e preferências
├── domain/          modelos e regras de negócio
├── notifications/   lembretes e resumo diário
├── sync/            envio ao Google Agenda
└── ui/              telas, componentes e tema
app/src/test/        testes unitários
docs/                documentação técnica
scripts/             utilitários de build
```

## Limitações conhecidas

- O envio ao Google Agenda exige colar um token manualmente, e ele expira em cerca de 1 hora.
- O backup JSON não inclui os arquivos anexados.
- Os lembretes usam alarmes inexatos e podem atrasar alguns minutos.

## Licença

Código sob a [Apache License 2.0](LICENSE). As fontes Inter, JetBrains Mono e Plus Jakarta Sans seguem a SIL Open Font License 1.1, com os textos em [licenses/](licenses/).
