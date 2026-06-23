package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.data.AppDatabase
import com.example.data.ChannelDirectory
import com.example.data.ChannelFavorite
import com.example.data.ChannelRepository
import com.example.data.UserAccount
import com.example.data.AppStateLog
import com.example.ui.components.VideoPlayerView
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VelvetDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    private lateinit var database: AppDatabase
    private lateinit var repository: ChannelRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Setup local Room persistence system dynamically
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "liveiptv_database"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
        repository = ChannelRepository(database.channelFavoriteDao())

        setContent {
            MyApplicationTheme {
                MainAppScreen(repository = repository, onExit = {
                    finishAndRemoveTask()
                })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    repository: ChannelRepository,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Database states
    var isVerified by remember { mutableStateOf<Boolean?>(null) }
    val favoritesList by repository.allFavorites.collectAsState(initial = emptyList())

    // UI Interactive States
    val channels = ChannelDirectory.channelsList
    var selectedChannel by remember { mutableStateOf(channels.first()) }
    var activeUrlOverride by remember { mutableStateOf<String?>(null) }
    var searchCategoryFilter by remember { mutableStateOf("TODOS") }
    var searchQuery by remember { mutableStateOf("") }
    var userChatInput by remember { mutableStateOf("") }
    var forceVisualSimulation by remember { mutableStateOf(false) }

    // Floating verification states
    var ageVerificationErrorMsg by remember { mutableStateOf<String?>(null) }
    var showUrlCustomizerDialog by remember { mutableStateOf(false) }
    var customUrlInput by remember { mutableStateOf("") }
    val simulatedChatList = remember { mutableStateListOf<Pair<String, String>>() }

    // Init state from Room
    LaunchedEffect(Unit) {
        isVerified = repository.isAgeVerified()

        // Populate initial simulated interactive chat rooms
        simulatedChatList.add("Moderador" to "Bienvenido al chat de transmisiones en vivo. Respeta a los miembros.")
        simulatedChatList.add("User_Alpha" to "Excelente velocidad de transmisión en el canal!")
        simulatedChatList.add("Gamer_X" to "AdultIPTV.net Gay transmite en vivo 24/7?")
    }

    // Dynamic simulated traffic so it looks 100% active, live and real
    LaunchedEffect(selectedChannel) {
        activeUrlOverride = repository.getFavorite(selectedChannel.name)?.customStreamUrl
        delay(1500L)
        while (true) {
            val randomPhrase = ChannelDirectory.simulatedChats.random()
            val randomUser = "Visor_" + Random.nextInt(100, 999)
            if (simulatedChatList.size > 20) {
                simulatedChatList.removeAt(0)
            }
            simulatedChatList.add(randomUser to randomPhrase)
            delay(Random.nextLong(4000L, 8000L))
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_layout_scaffold"),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VelvetDark)
                .padding(innerPadding)
        ) {
            // Screen router based on age verification
            when (isVerified) {
                null -> {
                    // Quick beautiful loading splash
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NeonMagenta)
                    }
                }
                false -> {
                    // Full screen edge-to-edge mature warning dialog window
                    AgeVerificationGateway(
                        errorMessage = ageVerificationErrorMsg,
                        onConfirm = {
                            coroutineScope.launch {
                                repository.saveVerification(true)
                                isVerified = true
                                ageVerificationErrorMsg = null
                                Toast.makeText(context, "Acceso Autorizado. Bienvenido.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDecline = {
                            ageVerificationErrorMsg = "Acceso Denegado. Debes tener +18 años para visualizar este contenido."
                            onExit()
                        }
                    )
                }
                true -> {
                    // Safe and rich main portal content layout
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Custom luxury top header
                        TopHeaderView(
                            onResetVerification = {
                                coroutineScope.launch {
                                    repository.clearVerification()
                                    isVerified = false
                                    Toast.makeText(context, "Saliendo de la zona +18...", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )

                        // Main responsive layout: split screen (Player at top/side, Channel Directory and Chat)
                        // This handles fluidly on tall and wide screen classes
                        BoxWithConstraints(modifier = Modifier.weight(1f)) {
                            val availableWidth = maxWidth
                            if (availableWidth < 720.dp) {
                                // Vertical Mobile layout
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Live player visual component
                                    val currentPlayingUrl = activeUrlOverride ?: selectedChannel.defaultUrl
                                    VideoPlayerView(
                                        streamUrl = currentPlayingUrl,
                                        backupUrl = selectedChannel.backupUrl,
                                        channelName = selectedChannel.name,
                                        useSimulatedVisuals = forceVisualSimulation,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .padding(horizontal = 12.dp)
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Display controls overlay
                                    PlayerToolbar(
                                        selectedChannel = selectedChannel,
                                        activeUrlOverride = activeUrlOverride,
                                        forceVisualSimulation = forceVisualSimulation,
                                        favoritesList = favoritesList,
                                        onToggleSimulation = { forceVisualSimulation = !forceVisualSimulation },
                                        onCustomUrlClick = {
                                            customUrlInput = activeUrlOverride ?: selectedChannel.defaultUrl
                                            showUrlCustomizerDialog = true
                                        },
                                        onToggleFavorite = {
                                            coroutineScope.launch {
                                                val existing = favoritesList.find { it.channelName == selectedChannel.name }
                                                val isFavNow = !(existing?.isFavorite ?: false)
                                                repository.setFavorite(selectedChannel.name, isFavNow)
                                                Toast.makeText(
                                                    context,
                                                    if (isFavNow) "Añadido a favoritos" else "Quitado de favoritos",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )

                                    // Split lower tabs for DIRECTORY and LIVE CHAT
                                    var activeSectionTab by remember { mutableStateOf("CANALES") }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .background(Color(0xFF131018), RoundedCornerShape(8.dp))
                                            .padding(4.dp)
                                    ) {
                                        TabIndicatorButton(
                                            title = "DIRECTORIO (${channels.size})",
                                            isActive = activeSectionTab == "CANALES",
                                            modifier = Modifier.weight(1f),
                                            onClick = { activeSectionTab = "CANALES" }
                                        )
                                        TabIndicatorButton(
                                            title = "SALA CHAT (${simulatedChatList.size})",
                                            isActive = activeSectionTab == "CHAT",
                                            modifier = Modifier.weight(1f),
                                            onClick = { activeSectionTab = "CHAT" }
                                        )
                                    }

                                    if (activeSectionTab == "CANALES") {
                                        ChannelListDirectory(
                                            channels = channels,
                                            favoritesList = favoritesList,
                                            selectedChannel = selectedChannel,
                                            searchQuery = searchQuery,
                                            searchCategoryFilter = searchCategoryFilter,
                                            onSearchQueryChange = { searchQuery = it },
                                            onCategoryChange = { searchCategoryFilter = it },
                                            onChannelSelect = {
                                                selectedChannel = it
                                                activeUrlOverride = null
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        InteractiveChatPanel(
                                            chatList = simulatedChatList,
                                            userInput = userChatInput,
                                            onUserInputChange = { userChatInput = it },
                                            onSendMessage = {
                                                if (userChatInput.isNotBlank()) {
                                                    simulatedChatList.add("Tú" to userChatInput)
                                                    userChatInput = ""
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                // Wide Tablet landscape layout (Canonical List-Detail)
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .fillMaxHeight()
                                    ) {
                                        val currentPlayingUrl = activeUrlOverride ?: selectedChannel.defaultUrl
                                        VideoPlayerView(
                                            streamUrl = currentPlayingUrl,
                                            backupUrl = selectedChannel.backupUrl,
                                            channelName = selectedChannel.name,
                                            useSimulatedVisuals = forceVisualSimulation,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .padding(12.dp)
                                        )

                                        PlayerToolbar(
                                            selectedChannel = selectedChannel,
                                            activeUrlOverride = activeUrlOverride,
                                            forceVisualSimulation = forceVisualSimulation,
                                            favoritesList = favoritesList,
                                            onToggleSimulation = { forceVisualSimulation = !forceVisualSimulation },
                                            onCustomUrlClick = {
                                                customUrlInput = activeUrlOverride ?: selectedChannel.defaultUrl
                                                showUrlCustomizerDialog = true
                                            },
                                            onToggleFavorite = {
                                                coroutineScope.launch {
                                                    val existing = favoritesList.find { it.channelName == selectedChannel.name }
                                                    val isFavNow = !(existing?.isFavorite ?: false)
                                                    repository.setFavorite(selectedChannel.name, isFavNow)
                                                }
                                            }
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        InteractiveChatPanel(
                                            chatList = simulatedChatList,
                                            userInput = userChatInput,
                                            onUserInputChange = { userChatInput = it },
                                            onSendMessage = {
                                                if (userChatInput.isNotBlank()) {
                                                    simulatedChatList.add("Tú" to userChatInput)
                                                    userChatInput = ""
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    VerticalDivider(thickness = 1.dp, color = Color(0xFF231E2D))

                                    ChannelListDirectory(
                                        channels = channels,
                                        favoritesList = favoritesList,
                                        selectedChannel = selectedChannel,
                                        searchQuery = searchQuery,
                                        searchCategoryFilter = searchCategoryFilter,
                                        onSearchQueryChange = { searchQuery = it },
                                        onCategoryChange = { searchCategoryFilter = it },
                                        onChannelSelect = {
                                            selectedChannel = it
                                            activeUrlOverride = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Customizable stream URLs modal config dialogue
            if (showUrlCustomizerDialog) {
                AlertDialog(
                    onDismissRequest = { showUrlCustomizerDialog = false },
                    title = {
                        Text(
                            text = "Avanzado: Enlace Custom IPTV",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                    },
                    text = {
                        Column {
                            Text(
                                text = "Puedes reemplazar el enlace de transmisión original por un HLS m3u8 alternativo para ${selectedChannel.name}:",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = customUrlInput,
                                onValueChange = { customUrlInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("http://...", color = Color.Gray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonMagenta,
                                    unfocusedBorderColor = Color.Gray,
                                    focusedLabelColor = NeonMagenta,
                                    focusedContainerColor = Color(0xFF131018),
                                    unfocusedContainerColor = Color(0xFF131018),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Atención: Asegúrate de ingresar un stream .m3u8 funcional para evitar cortes en ExoPlayer.",
                                color = Color.Yellow,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    repository.setFavorite(
                                        channelName = selectedChannel.name,
                                        isFav = favoritesList.find { it.channelName == selectedChannel.name }?.isFavorite ?: false,
                                        customUrl = if (customUrlInput.trim().isNotEmpty()) customUrlInput.trim() else null
                                    )
                                    activeUrlOverride = if (customUrlInput.trim().isNotEmpty()) customUrlInput.trim() else null
                                    showUrlCustomizerDialog = false
                                    Toast.makeText(context, "Enlace IPTV actualizado de verdad", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta)
                        ) {
                            Text("Guardar Enlace")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showUrlCustomizerDialog = false }
                        ) {
                            Text("Cancelar", color = Color.Gray)
                        }
                    },
                    containerColor = Color(0xFF131018)
                )
            }
        }
    }
}

/**
 * Top header display representing security brand and status
 */
@Composable
fun TopHeaderView(onResetVerification: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "STREAM DECODIFICADO +18",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = Color.White
            )
            Text(
                text = "Acceso verificado • IPTV HLS Directo",
                fontSize = 11.sp,
                color = TextSecondary
            )
        }

        // Settings option to let user safely exit/reset age verification manually
        IconButton(
            onClick = onResetVerification,
            modifier = Modifier
                .background(Color(0xFF191522), CircleShape)
                .testTag("reset_age_verification_button")
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Restablecer Mayoría de edad",
                tint = NeonMagenta,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun TabIndicatorButton(
    title: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) NeonMagenta else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isActive) Color.White else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PlayerToolbar(
    selectedChannel: ChannelDirectory.StreamChannel,
    activeUrlOverride: String?,
    forceVisualSimulation: Boolean,
    favoritesList: List<ChannelFavorite>,
    onToggleSimulation: () -> Unit,
    onCustomUrlClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isFavorite = favoritesList.find { it.channelName == selectedChannel.name }?.isFavorite == true

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131018)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedChannel.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedChannel.secondaryTitle,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Update stream URL trigger
                    IconButton(
                        onClick = onCustomUrlClick,
                        modifier = Modifier
                            .background(Color(0xFF1F1A28), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Personalizar Enlace",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Favorite trigger
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .background(if (isFavorite) NeonMagenta.copy(alpha = 0.2f) else Color(0xFF1F1A28), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (isFavorite) NeonMagenta else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1F1928))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Viewers count pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF150F1F), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBox,
                        contentDescription = "Espectadores",
                        tint = Color.Cyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${selectedChannel.viewersCount} espectando",
                        color = Color.Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Decoder failover trigger
                Button(
                    onClick = onToggleSimulation,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (forceVisualSimulation) Color(0xFF191222) else NeonMagenta
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(
                        imageVector = if (forceVisualSimulation) Icons.Default.Refresh else Icons.Default.CheckCircle,
                        contentDescription = "Fallas",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (forceVisualSimulation) "Usar ExoPlayer" else "Probar Decodificador",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Interactive scrolling channel grid directory complete with category filters and search
 */
@Composable
fun ChannelListDirectory(
    channels: List<ChannelDirectory.StreamChannel>,
    favoritesList: List<ChannelFavorite>,
    selectedChannel: ChannelDirectory.StreamChannel,
    searchQuery: String,
    searchCategoryFilter: String,
    onSearchQueryChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onChannelSelect: (ChannelDirectory.StreamChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val filteredList = remember(channels, searchQuery, searchCategoryFilter, favoritesList) {
        val stripAccents: (String) -> String = { input ->
            val normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
            normalized.replace("\\p{InCombiningDiacriticalMarks}".toRegex(), "")
        }
        val queryNormalized = stripAccents(searchQuery).trim()
        channels.filter { ch ->
            val isFav = favoritesList.find { it.channelName == ch.name }?.isFavorite == true
            val matchesCategory = when (searchCategoryFilter) {
                "TODOS" -> true
                "FAVORITOS" -> isFav
                else -> ch.category == searchCategoryFilter
            }
            val matchesQuery = queryNormalized.isEmpty() ||
                    stripAccents(ch.name).contains(queryNormalized, ignoreCase = true) ||
                    stripAccents(ch.description).contains(queryNormalized, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    Column(modifier = modifier.padding(horizontal = 12.dp)) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("search_channels_field"),
            placeholder = { Text("Buscar transmisiones +18...", color = Color.Gray, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Color.Gray, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonMagenta,
                unfocusedBorderColor = Color(0xFF2C163F),
                focusedContainerColor = Color(0xFF131018),
                unfocusedContainerColor = Color(0xFF131018),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Categories pill container
        val categories = listOf("TODOS", "FAVORITOS", "POV", "Threesome", "Gay", "Blonde", "Private", "XXL", "SiteRip")
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(categories) { cat ->
                val isSelected = cat == searchCategoryFilter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) NeonMagenta else Color(0xFF131018))
                        .clickable { onCategoryChange(cat) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) Color.White else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Active listing channel directory
        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No se encontraron transmisiones activas.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filteredList) { ch ->
                    val isSelected = ch.name == selectedChannel.name
                    val hasFavorite = favoritesList.find { it.channelName == ch.name }?.isFavorite == true

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFF1D1426) else Color(0xFF131018)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChannelSelect(ch) }
                            .testTag("channel_card_${ch.name.replace(" ", "_").replace(":", "_")}"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Signal glow indicator
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) NeonMagenta else Color(0xFF2C163F)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.PlayArrow else Icons.Default.Refresh,
                                    contentDescription = "Play",
                                    tint = if (isSelected) Color.White else NeonMagenta,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ch.description,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (hasFavorite) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Favorito",
                                    tint = NeonMagenta,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive simulated chat panel matching user-experience indicators
 */
@Composable
fun InteractiveChatPanel(
    chatList: List<Pair<String, String>>,
    userInput: String,
    onUserInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Scroll to bottom dynamically whenever new messages are generated
    LaunchedEffect(chatList.size) {
        if (chatList.isNotEmpty()) {
            listState.animateScrollToItem(chatList.size - 1)
        }
    }

    Column(
        modifier = modifier
            .padding(12.dp)
            .background(Color(0xFF0F0B14), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(
            text = "SALA CHAT EN VIVO - DIRECTO SATÉLITE",
            color = NeonMagenta,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(chatList) { item ->
                val (author, text) = item
                val isMe = author == "Tú"
                val isMod = author == "Moderador"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = author,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = when {
                                isMe -> Color.Cyan
                                isMod -> NeonMagenta
                                else -> TextSecondary
                            }
                        )
                        if (isMod) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ADMIN",
                                fontSize = 8.sp,
                                color = Color.White,
                                modifier = Modifier
                                    .background(NeonMagenta, RoundedCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Message input bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = userInput,
                onValueChange = onUserInputChange,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("chat_input_field"),
                placeholder = { Text("Escribe un mensaje de verdad...", color = Color.Gray, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonMagenta,
                    unfocusedBorderColor = Color(0xFF2C163F),
                    focusedContainerColor = Color(0xFF131018),
                    unfocusedContainerColor = Color(0xFF131018),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onSendMessage,
                modifier = Modifier
                    .background(NeonMagenta, CircleShape)
                    .size(40.dp)
                    .testTag("send_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Enviar",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Gorgeous full screen age verification gateway window with exact warnings of mature contents
 */
@Composable
fun AgeVerificationGateway(
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDecline: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F0B18), Color(0xFF050308))
                )
            )
            .padding(24.dp)
            .testTag("age_verification_gateway"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            // Giant caution icon with crimson layout
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .background(Color(0x11FF1A6B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Precaución",
                    tint = NeonMagenta,
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "AVISO EXCLUSIVO PARA MAYORES DE EDAD (+18)",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Esta aplicación contiene un directorio de transmisiones de televisión en vivo IPTV con temáticas y contenido para adultos. Para acceder, debes certificar libre y legalmente que tienes la edad permitida en tu jurisdicción (+18).",
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                color = TextSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // Buttons
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("verify_yes_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "SÍ, SOY MAYOR DE EDAD (+18)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDecline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("verify_no_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = TextSecondary
                )
            ) {
                Text(
                    text = "NO, SALIR DE LA APP",
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "La señal en vivo proviene exclusivamente de fuentes IPTV públicas de AdultIPTV.net. Al ingresar declaras aceptar los términos y condiciones de navegación segura.",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                color = Color.Gray,
                lineHeight = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthGateway(
    repository: ChannelRepository,
    onLoginSuccess: (UserAccount) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    
    var isSignUpTab by remember { mutableStateOf(false) }

    // Input States
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var privacyAccepted by remember { mutableStateOf(true) }

    // Validation / Progress states
    var authError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    // Google Sign-In helper states
    var showGooglePicker by remember { mutableStateOf(false) }
    var isSelectingAccount by remember { mutableStateOf(false) }
    var selectedGoogleEmail by remember { mutableStateOf("") }
    var selectedGoogleName by remember { mutableStateOf("") }

    if (showGooglePicker) {
        AlertDialog(
            onDismissRequest = { if (!isSelectingAccount) showGooglePicker = false },
            containerColor = Color(0xFF1E1C24),
            shape = RoundedCornerShape(16.dp),
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) {
                    // Colored Google simple logo representation
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Elige una cuenta",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "para continuar en AdultIPTV Player",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(color = Color(0x11FFFFFF), modifier = Modifier.padding(bottom = 12.dp))

                    // Account 1: Kelsie Tewis (User's real email!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isSelectingAccount) {
                                isSelectingAccount = true
                                selectedGoogleEmail = "kelsietewis18@gmail.com"
                                selectedGoogleName = "Kelsie Tewis"
                            }
                            .background(Color(0xFF131018))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF3F51B5)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("K", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Kelsie Tewis", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("kelsietewis18@gmail.com", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    // Account 2: Invitado Premium
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isSelectingAccount) {
                                isSelectingAccount = true
                                selectedGoogleEmail = "invitado.premium@gmail.com"
                                selectedGoogleName = "Invitado Premium"
                            }
                            .background(Color(0xFF131018))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4CAF50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("I", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Invitado Premium", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("invitado.premium@gmail.com", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    
                    if (isSelectingAccount) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonMagenta, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Iniciando sesión...", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (!isSelectingAccount) showGooglePicker = false },
                    enabled = !isSelectingAccount
                ) {
                    Text("Cancelar", color = NeonMagenta)
                }
            }
        )
    }

    LaunchedEffect(selectedGoogleEmail) {
        if (selectedGoogleEmail.isNotEmpty()) {
            delay(1500L) // Realistic simulated delay
            val existing = repository.getUserByEmail(selectedGoogleEmail)
            val finalUser = existing ?: UserAccount(
                email = selectedGoogleEmail,
                displayName = selectedGoogleName,
                passwordHash = "",
                isGoogleUser = true
            )
            if (existing == null) {
                repository.registerUser(finalUser)
            }
            onLoginSuccess(finalUser)
            isSelectingAccount = false
            showGooglePicker = false
            Toast.makeText(context, "Bienvenido, " + finalUser.displayName, Toast.LENGTH_LONG).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VelvetDark)
            .padding(24.dp)
            .testTag("auth_gateway_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 450.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Elegant app logo
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF131018)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Logo Live TV",
                    tint = NeonMagenta,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "IPTV PREMIUM PORTAL",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Accede a tu directorio exclusivo de canales en vivo",
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Custom Elegant Tab Selection Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF131018))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isSignUpTab) NeonMagenta else Color.Transparent)
                        .clickable {
                            isSignUpTab = false
                            authError = null
                        }
                        .padding(vertical = 10.dp)
                        .testTag("signin_tab_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Iniciar Sesión",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSignUpTab) NeonMagenta else Color.Transparent)
                        .clickable {
                            isSignUpTab = true
                            authError = null
                        }
                        .padding(vertical = 10.dp)
                        .testTag("signup_tab_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Crear Cuenta propia",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Inputs fields based on tab
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSignUpTab) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nombre Completo") },
                        placeholder = { Text("Ej. Kelsie Tewis") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_name_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonMagenta,
                            unfocusedBorderColor = Color(0xFF2E2A38),
                            focusedLabelColor = NeonMagenta,
                            unfocusedLabelColor = TextSecondary,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF131018),
                            unfocusedContainerColor = Color(0xFF131018)
                        )
                    )
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Correo Electrónico (Email)") },
                    placeholder = { Text("ejemplo@correo.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("auth_email_field"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonMagenta,
                        unfocusedBorderColor = Color(0xFF2E2A38),
                        focusedLabelColor = NeonMagenta,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF131018),
                        unfocusedContainerColor = Color(0xFF131018)
                    )
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Contraseña (mín. 4 caracteres)") },
                    placeholder = { Text("••••••••") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth().testTag("auth_password_field"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonMagenta,
                        unfocusedBorderColor = Color(0xFF2E2A38),
                        focusedLabelColor = NeonMagenta,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF131018),
                        unfocusedContainerColor = Color(0xFF131018)
                    )
                )

                if (isSignUpTab) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { privacyAccepted = !privacyAccepted }
                    ) {
                        Checkbox(
                            checked = privacyAccepted,
                            onCheckedChange = { privacyAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = NeonMagenta),
                            modifier = Modifier.testTag("auth_privacy_checkbox")
                        )
                        Text(
                            text = "Acepto los términos de acceso +18",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (authError != null) {
                Text(
                    text = authError!!,
                    color = Color.Red,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp).testTag("auth_error_text")
                )
            }

            // Submit Button
            Button(
                onClick = {
                    if (emailInput.isBlank() || passwordInput.isBlank() || (isSignUpTab && nameInput.isBlank())) {
                        authError = "Por favor completa todos los campos requeridos."
                        return@Button
                    }
                    if (!emailInput.contains("@")) {
                        authError = "Ingresa un correo electrónico válido."
                        return@Button
                    }
                    if (passwordInput.length < 4) {
                        authError = "La contraseña debe tener mínimo 4 caracteres."
                        return@Button
                    }
                    if (isSignUpTab && !privacyAccepted) {
                        authError = "Debes aceptar los términos de acceso +18."
                        return@Button
                    }

                    isLoading = true
                    authError = null

                    coroutineScope.launch {
                        delay(1000L) // Beautiful realism
                        if (isSignUpTab) {
                            val existing = repository.getUserByEmail(emailInput.lowercase())
                            if (existing != null) {
                                authError = "Esta cuenta de correo ya se encuentra registrada."
                                isLoading = false
                            } else {
                                val newUser = UserAccount(
                                    email = emailInput.lowercase(),
                                    displayName = nameInput,
                                    passwordHash = passwordInput // simple string storage for local database
                                )
                                repository.registerUser(newUser)
                                isLoading = false
                                onLoginSuccess(newUser)
                                Toast.makeText(context, "¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            val user = repository.getUserByEmail(emailInput.lowercase())
                            if (user == null || user.passwordHash != passwordInput || user.isGoogleUser) {
                                authError = "Credenciales incorrectas o la cuenta no existe."
                                isLoading = false
                            } else {
                                isLoading = false
                                onLoginSuccess(user)
                                Toast.makeText(context, "¡Ingreso exitoso!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_submit_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (isSignUpTab) "CREAR MI CUENTA PROPIA" else "INICIAR SESIÓN",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x11FFFFFF))
                Text(
                    text = "o también mediante",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x11FFFFFF))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Google Sign-In Button with proper design
            Button(
                onClick = { showGooglePicker = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("google_auth_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Styled colored Google "G" representation
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F1F1)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Iniciar sesión con Google",
                        color = Color(0xFF333333),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
