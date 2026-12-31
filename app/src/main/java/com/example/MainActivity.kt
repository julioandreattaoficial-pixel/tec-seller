package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.Demanda
import com.example.domain.StatusDemanda
import com.example.notifications.NotificacaoHelper
import com.example.ui.MainViewModel
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.ClientesScreen
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.DemandaFormDialog
import com.example.ui.screens.HojeScreen
import com.example.ui.screens.TiposScreen
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.TecSellerTheme
import kotlinx.coroutines.flow.MutableStateFlow

private const val ROUTE_AGENDA = "agenda"
private const val ROUTE_HOJE = "hoje"
private const val ROUTE_CLIENTES = "clientes"
private const val ROUTE_TIPOS = "tipos"
private const val ROUTE_CONFIG = "config"

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
    private val destinoNotificacaoFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificacaoHelper.garantirCanais(this)
        processarDestinoIntent(intent)
        enableEdgeToEdge()
        setContent {
            TecSellerTheme {
                val vm: MainViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                val destinoPendente by destinoNotificacaoFlow.collectAsStateWithLifecycle()

                LaunchedEffect(state.prefs.pinAtivo, state.prefs.protegerClientesEInadimplencia) {
                    if (state.prefs.pinAtivo && state.prefs.protegerClientesEInadimplencia) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                TecSellerApp(
                    vm = vm,
                    destinoPendente = destinoPendente,
                    onConsumirDestino = { destinoNotificacaoFlow.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        processarDestinoIntent(intent)
    }

    internal fun processarDestinoIntent(intent: Intent?) {
        val destino = intent?.getStringExtra(NotificacaoHelper.EXTRA_DESTINO_ABA)
        if (!destino.isNullOrBlank()) {
            destinoNotificacaoFlow.value = destino
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TecSellerApp(
    vm: MainViewModel,
    destinoPendente: String? = null,
    onConsumirDestino: () -> Unit = {},
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.atualizarReferenciaTemporal()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var demandaEmFormulario by remember { mutableStateOf<Demanda?>(null) }
    var mostrarFormularioDemanda by remember { mutableStateOf(false) }

    val permissaoNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificacaoHelper.temPermissaoNotificacao(context)
        ) {
            permissaoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(destinoPendente) {
        if (destinoPendente == NotificacaoHelper.DESTINO_HOJE) {
            navController.navigate(ROUTE_HOJE) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
            onConsumirDestino()
        }
    }

    val itensNavegacao = remember {
        listOf(
            NavItem(ROUTE_AGENDA, "Agenda", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavItem(ROUTE_HOJE, "Hoje", Icons.Filled.Today, Icons.Outlined.Today),
            NavItem(ROUTE_CLIENTES, "Clientes", Icons.Filled.People, Icons.Outlined.People),
            NavItem(ROUTE_TIPOS, "Tipos", Icons.Filled.Category, Icons.Outlined.Category),
            NavItem(ROUTE_CONFIG, "Config", Icons.Filled.Settings, Icons.Outlined.Settings),
        )
    }

    LaunchedEffect(state.filters.mensagemFeedback) {
        val msg = state.filters.mensagemFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.limparFeedback()
        }
    }

    val abrirAgendaIntent: (Demanda) -> Unit = remember(vm, context) {
        { demanda ->
            val intent = vm.criarIntentAgendaFallback(demanda)
            runCatching { context.startActivity(intent) }
                .onFailure { vm.registrarFeedback("Nenhum aplicativo de agenda encontrado neste dispositivo.") }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val isWideLayout = maxWidth >= 760.dp

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Tec. Seller",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.testTag("top_app_bar_title"),
                            )
                            if (state.outbox.isNotEmpty()) {
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    color = AgroForestContainer,
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = "${state.outbox.size} pendente(s) sync",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgroForest,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (state.prefs.pinAtivo && state.acessoDesbloqueado) {
                            IconButton(
                                onClick = { vm.bloquearSessao() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_bloquear_lgpd"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Bloquear dados LGPD",
                                    tint = AgroForest,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = AgroForest,
                    ),
                )
            },
            bottomBar = {
                if (!isWideLayout) {
                    NavigationBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        itensNavegacao.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_${item.route}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val rotaAtual = currentDestination?.route ?: ROUTE_AGENDA
                if (rotaAtual == ROUTE_AGENDA || rotaAtual == ROUTE_HOJE) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            demandaEmFormulario = null
                            mostrarFormularioDemanda = true
                        },
                        containerColor = AgroForest,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Nova Demanda") },
                        modifier = Modifier.testTag("fab_nova_demanda"),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideLayout) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        itensNavegacao.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.route}"),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_AGENDA,
                        enterTransition = {
                            fadeIn(animationSpec = tween(180)) +
                                slideInHorizontally(animationSpec = tween(200)) { it / 18 }
                        },
                        exitTransition = {
                            fadeOut(animationSpec = tween(150))
                        },
                        popEnterTransition = {
                            fadeIn(animationSpec = tween(180)) +
                                slideInHorizontally(animationSpec = tween(200)) { -it / 18 }
                        },
                        popExitTransition = {
                            fadeOut(animationSpec = tween(150))
                        },
                    ) {
                        composable(ROUTE_AGENDA) {
                            AgendaScreen(
                                state = state,
                                isWideLayout = isWideLayout,
                                onAlternarModoCalendario = vm::alternarModoCalendario,
                                onNavegarPeriodo = vm::navegarPeriodo,
                                onIrParaHoje = vm::irParaHoje,
                                onSelecionarDia = vm::selecionarDia,
                                onAlternarModoOrdenacao = vm::alternarModoOrdenacao,
                                onSetFiltroStatus = vm::setFiltroStatus,
                                onSetTermoBusca = vm::setTermoBusca,
                                onNovaDemanda = {
                                    demandaEmFormulario = null
                                    mostrarFormularioDemanda = true
                                },
                                onEditarDemanda = { demanda ->
                                    demandaEmFormulario = demanda
                                    mostrarFormularioDemanda = true
                                },
                                onConcluirDemanda = { vm.atualizarStatusDemanda(it, StatusDemanda.CONCLUIDA) },
                                onCancelarDemanda = { vm.atualizarStatusDemanda(it, StatusDemanda.CANCELADA) },
                                onExcluirDemanda = vm::excluirDemanda,
                                onAbrirAgendaIntent = abrirAgendaIntent,
                            )
                        }
                        composable(ROUTE_HOJE) {
                            HojeScreen(
                                state = state,
                                onNovaDemanda = {
                                    demandaEmFormulario = null
                                    mostrarFormularioDemanda = true
                                },
                                onEditarDemanda = { demanda ->
                                    demandaEmFormulario = demanda
                                    mostrarFormularioDemanda = true
                                },
                                onConcluirDemanda = { vm.atualizarStatusDemanda(it, StatusDemanda.CONCLUIDA) },
                                onCancelarDemanda = { vm.atualizarStatusDemanda(it, StatusDemanda.CANCELADA) },
                                onExcluirDemanda = vm::excluirDemanda,
                                onAbrirAgendaIntent = abrirAgendaIntent,
                            )
                        }
                        composable(ROUTE_CLIENTES) {
                            ClientesScreen(
                                state = state,
                                isWideLayout = isWideLayout,
                                onBuscaClientesChange = vm::setTermoBuscaClientes,
                                onSelecionarFiltroLocalidade = vm::setFiltroLocalidadeClientes,
                                onDesbloquearPin = vm::tentarDesbloquearPin,
                                onSalvarCliente = vm::salvarCliente,
                                onExcluirCliente = vm::excluirCliente,
                                onSalvarEventoTimeline = vm::salvarEventoTimeline,
                                onExcluirEventoTimeline = vm::excluirEventoTimeline,
                                onSalvarTabelaModelo = vm::salvarTabelaModelo,
                                onEditarDemanda = { demanda ->
                                    demandaEmFormulario = demanda
                                    mostrarFormularioDemanda = true
                                },
                                onConcluirDemanda = { vm.atualizarStatusDemanda(it, StatusDemanda.CONCLUIDA) },
                                onFeedback = vm::registrarFeedback,
                            )
                        }
                        composable(ROUTE_TIPOS) {
                            TiposScreen(
                                state = state,
                                onAtualizarCorTipo = vm::atualizarCorTipo,
                                onCriarTipoCustomizado = vm::salvarTipoCustomizado,
                            )
                        }
                        composable(ROUTE_CONFIG) {
                            ConfigScreen(
                                state = state,
                                onSalvarConfigGoogle = vm::salvarConfigGoogle,
                                onDesconectarGoogle = vm::desconectarGoogle,
                                onSincronizarAgora = vm::sincronizarAgora,
                                onExportarBackupJson = vm::exportarBackupJsonString,
                                onImportarBackupJson = vm::importarBackupJsonString,
                                onFeedback = vm::registrarFeedback,
                                onDefinirPin = vm::definirPin,
                                onDesativarPin = vm::desativarPin,
                                onSetProtegerLgpd = vm::setProtegerLgpd,
                                onBloquearAgora = vm::bloquearSessao,
                                onSalvarConfigNotificacoes = vm::salvarConfigNotificacoes,
                                onTestarNotificacaoResumo = vm::enviarNotificacaoResumoTeste,
                                onSalvarTabelaModelo = vm::salvarTabelaModelo,
                                onExcluirTabelaModelo = vm::excluirTabelaModelo,
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarFormularioDemanda) {
        DemandaFormDialog(
            demandaEdicao = demandaEmFormulario,
            tipos = state.tipos,
            clientes = state.clientes,
            localidades = state.localidades,
            ultimoVendedor = state.prefs.ultimoVendedor,
            diaSugerido = state.filters.diaSelecionado,
            onDismiss = { mostrarFormularioDemanda = false },
            onCriarClienteRapido = vm::salvarClienteRapido,
            onSalvar = { demanda, gerarPosColeta ->
                vm.salvarDemanda(demanda, gerarPosColeta)
                mostrarFormularioDemanda = false
            },
            onExcluir = { demanda ->
                vm.excluirDemanda(demanda)
                mostrarFormularioDemanda = false
            },
        )
    }
    }
}
