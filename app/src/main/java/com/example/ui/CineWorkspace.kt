package com.example.ui

import android.graphics.PointF
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DrawingStroke
import com.example.data.Project
import com.example.data.StoryboardFrame
import com.example.data.DrawingSerializer
import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

fun safeParseColor(colorHex: String, defaultColor: Color = Color.White): Color {
    if (colorHex.isEmpty()) return defaultColor
    return try {
        val formatted = if (colorHex.startsWith("#")) colorHex else "#$colorHex"
        Color(android.graphics.Color.parseColor(formatted))
    } catch (e: Exception) {
        defaultColor
    }
}

@Composable
fun CineWorkspace(
    viewModel: CineViewModel,
    modifier: Modifier = Modifier
) {
    val selectedProject by viewModel.selectedProject.collectAsState()
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (selectedProject == null) {
            ProjectListScreen(viewModel)
        } else {
            ActiveStudioScreen(viewModel, selectedProject!!)
        }
    }
}

@Composable
fun ProjectListScreen(viewModel: CineViewModel) {
    val projects by viewModel.allProjects.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var projectTitle by remember { mutableStateOf("") }
    var projectSynopsis by remember { mutableStateOf("") }
    var projectAspect by remember { mutableStateOf("16:9") }
    
    val context = LocalContext.current

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkGraySurface)
                    .statusBarsPadding()
                    .padding(vertical = 16.dp, horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "CineStoryboard Studio",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Professional cinematic pre-production suite",
                            fontSize = 12.sp,
                            color = Color.LightGray
                        )
                    }
                    
                    Button(
                        onClick = {
                            projectTitle = ""
                            projectSynopsis = ""
                            projectAspect = "16:9"
                            showCreateDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("create_project_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "New Pitch")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Project", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Text(
                text = "Recent Projects",
                fontSize = 18.sp,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (projects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkGraySurface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = "No films",
                            tint = Color.DarkGray,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Your studio is empty",
                            fontSize = 18.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Create a film project to design storyboards, build interactive animatics, and render final reels.",
                            fontSize = 14.sp,
                            color = Color.LightGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 320.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Initialize First Film", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(projects) { project ->
                        ProjectCard(project = project, onClick = {
                            viewModel.selectProject(project)
                        }, onDelete = {
                            viewModel.deleteProject(project)
                            Toast.makeText(context, "Project '${project.title}' deleted", Toast.LENGTH_SHORT).show()
                        })
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Initialize Short Film Project") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = projectTitle,
                        onValueChange = { projectTitle = it },
                        label = { Text("Film Title") },
                        placeholder = { Text("e.g., Deep Submersion") },
                        modifier = Modifier.fillMaxWidth().testTag("project_title_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary
                        ),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = projectSynopsis,
                        onValueChange = { projectSynopsis = it },
                        label = { Text("Logline / Idea Description") },
                        placeholder = { Text("e.g., A deep-sea diver's oxygen tank leaks as they discover an ancient submerged vault.") },
                        modifier = Modifier.fillMaxWidth().height(100.dp).testTag("project_synopsis_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary
                        )
                    )

                    Text(
                        text = "Format / Cinematic Aspect Ratio",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )

                    val aspects = listOf("16:9" to "Widescreen Flat", "2.39:1" to "Cinemascope Anamorphic", "9:16" to "Vertical Short / Reel", "4:3" to "Academy IMAX Standard")
                    Column {
                        aspects.forEach { (ratio, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { projectAspect = ratio }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (projectAspect == ratio),
                                    onClick = { projectAspect = ratio },
                                    colors = RadioButtonDefaults.colors(selectedColor = GoldPrimary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(text = ratio, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(text = label, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (projectTitle.trim().isNotEmpty()) {
                            viewModel.createProject(
                                title = projectTitle.trim(),
                                synopsis = projectSynopsis.trim(),
                                aspectRatio = projectAspect
                            )
                            showCreateDialog = false
                        } else {
                            Toast.makeText(context, "Please enter a valid title", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black)
                ) {
                    Text("Begin Production", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.LightGray)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = DarkGrayCard,
            titleContentColor = Color.White,
            textContentColor = Color.White
        )
    }
}

@Composable
fun ProjectCard(
    project: Project,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGrayCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Aspect ratio symbolic card preview
            Box(
                modifier = Modifier
                    .size(width = 80.dp, height = 50.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = "Format",
                        tint = GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = project.aspectRatio,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                if (project.synopsis.isNotEmpty()) {
                    Text(
                        text = project.synopsis,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Text(
                    text = "Aspect: " + project.aspectRatio + " • 24 fps master",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = DangerRedAccent.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun ActiveStudioScreen(viewModel: CineViewModel, project: Project) {
    val frames by viewModel.currentProjectFrames.collectAsState()
    val selectedFrame by viewModel.selectedFrame.collectAsState()
    val isPlayingAnimatic by viewModel.isPlayingAnimatic.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Storyboard & Sketch, 1: Animatic Theater, 2: Sequencer Timeline, 3: Production & AI

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerWidth = maxWidth
        val isTablet = containerWidth > 720.dp

        Scaffold(
            topBar = {
                StudioHeader(
                    project = project,
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it },
                    onBack = { viewModel.selectProject(null) },
                    onSave = { 
                        // Automatically auto-saves as changes occur, but acknowledge
                    }
                )
            },
            bottomBar = {
                if (!isTablet) {
                    NavigationBar(
                        containerColor = DarkGraySurface,
                        contentColor = Color.White,
                        tonalElevation = 8.dp,
                        modifier = Modifier.border(BorderStroke(1.dp, StudioBorder))
                    ) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Default.Brush, contentDescription = "Sketch") },
                            label = { Text("Storyboard", fontSize = 10.sp, fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OnHighlightContainer,
                                selectedTextColor = Color.White,
                                indicatorColor = HighlightContainer,
                                unselectedIconColor = Color(0xFFCAC4D0),
                                unselectedTextColor = Color(0xFFCAC4D0)
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Animatic") },
                            label = { Text("Animatic", fontSize = 10.sp, fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OnHighlightContainer,
                                selectedTextColor = Color.White,
                                indicatorColor = HighlightContainer,
                                unselectedIconColor = Color(0xFFCAC4D0),
                                unselectedTextColor = Color(0xFFCAC4D0)
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            icon = { Icon(Icons.Default.Layers, contentDescription = "Timeline") },
                            label = { Text("Timeline", fontSize = 10.sp, fontWeight = if (activeTab == 2) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OnHighlightContainer,
                                selectedTextColor = Color.White,
                                indicatorColor = HighlightContainer,
                                unselectedIconColor = Color(0xFFCAC4D0),
                                unselectedTextColor = Color(0xFFCAC4D0)
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "AI & export") },
                            label = { Text("Produce", fontSize = 10.sp, fontWeight = if (activeTab == 3) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OnHighlightContainer,
                                selectedTextColor = Color.White,
                                indicatorColor = HighlightContainer,
                                unselectedIconColor = Color(0xFFCAC4D0),
                                unselectedTextColor = Color(0xFFCAC4D0)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTablet) {
                    // Split screen tablet view
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left-side Storyboard frame thumbnail bar
                        Box(
                            modifier = Modifier
                                .width(240.dp)
                                .fillMaxHeight()
                                .background(DarkGraySurface)
                                .border(1.dp, Color.Black)
                        ) {
                            ThumbnailSidebar(
                                frames = frames,
                                selectedFrame = selectedFrame,
                                onFrameSelect = { viewModel.selectFrame(it) },
                                onCreateFrame = { viewModel.createEmptyFrame() },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Right side central workstation area
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            CentralWorkstation(
                                activeTab = activeTab,
                                viewModel = viewModel,
                                project = project,
                                frames = frames,
                                selectedFrame = selectedFrame,
                                isTablet = true,
                                onTabSelected = { activeTab = it }
                            )
                        }
                    }
                } else {
                    // Standard Handheld view
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Sub-header frames tray (Horizontal Scrollable)
                        if (activeTab != 1) { // Hide frames list in fullscreen Animatic mode
                            FrameSelectionTray(
                                frames = frames,
                                selectedFrame = selectedFrame,
                                onFrameSelect = { viewModel.selectFrame(it) },
                                onCreateFrame = { viewModel.createEmptyFrame() }
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            CentralWorkstation(
                                activeTab = activeTab,
                                viewModel = viewModel,
                                project = project,
                                frames = frames,
                                selectedFrame = selectedFrame,
                                isTablet = false,
                                onTabSelected = { activeTab = it }
                            )
                        }
                    }
                }

                // Overlay export state
                if (isExporting) {
                    ExportProgressOverlay(viewModel)
                }
            }
        }
    }
}

@Composable
fun StudioHeader(
    project: Project,
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkGraySurface)
            .statusBarsPadding()
            .border(BorderStroke(1.dp, StudioBorder))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(DarkGrayCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Main menu",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = project.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(GoldPrimary.copy(alpha = 0.15f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(text = project.aspectRatio, fontSize = 9.sp, color = GoldPrimary, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Draft v1.2 • ${project.fps} FPS • Cinematique Screenplay",
                            fontSize = 10.sp,
                            color = Color(0xFFCAC4D0)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Auto-saved Dot indicator from Timeline mockup (Rec Audio styled / Auto state)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(SoftGreenAccent)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "SAVED",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.W700,
                        color = Color(0xFFCAC4D0),
                        letterSpacing = 0.5.sp
                    )
                }

                // Premium Lavender Export Button
                Button(
                    onClick = { onTabSelected(3) }, // Move to produce segment
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryPurple,
                        contentColor = DeepVioletOnPrimary
                    ),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export draft",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Export",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FrameSelectionTray(
    frames: List<StoryboardFrame>,
    selectedFrame: StoryboardFrame?,
    onFrameSelect: (StoryboardFrame) -> Unit,
    onCreateFrame: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkGraySurface)
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Add slot
            Box(
                modifier = Modifier
                    .size(width = 72.dp, height = 54.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DarkGrayCard)
                    .clickable(onClick = onCreateFrame)
                    .border(1.dp, Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add frame", tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    Text("Add Frame", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(frames) { frame ->
                    val isSelected = frame.id == selectedFrame?.id
                    val cachedPaths = remember(frame.drawingData) {
                        try {
                            val strokeList = DrawingSerializer.deserializeStrokes(frame.drawingData)
                            strokeList.map { stroke ->
                                val path = Path().apply {
                                    if (stroke.points.isNotEmpty()) {
                                        moveTo(stroke.points[0].x * 0.15f, stroke.points[0].y * 0.15f)
                                        for (i in 1 until stroke.points.size) {
                                            lineTo(stroke.points[i].x * 0.15f, stroke.points[i].y * 0.15f)
                                        }
                                    }
                                }
                                val color = safeParseColor(stroke.colorHex)
                                Triple(stroke, path, color)
                            }
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 86.dp, height = 54.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) GoldPrimary.copy(alpha = 0.1f) else DarkGrayCard)
                            .clickable { onFrameSelect(frame) }
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) GoldPrimary else Color.DarkGray,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            // Paint simplified representation of local sketch
                            cachedPaths.forEach { (stroke, path, parsedColor) ->
                                drawPath(
                                    path = path,
                                    color = parsedColor,
                                    style = Stroke(width = stroke.brushWidth * 0.15f)
                                )
                            }
                        }

                        // Widescreen letterbox mask in tiny form
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    drawRect(Color.Black.copy(alpha = 0.3f), topLeft = Offset(0f, 0f), size = Size(size.width, size.height * 0.12f))
                                    drawRect(Color.Black.copy(alpha = 0.3f), topLeft = Offset(0f, size.height * 0.88f), size = Size(size.width, size.height * 0.12f))
                                }
                        )

                        // Index circle
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) GoldPrimary else Color.Black)
                                .align(Alignment.TopStart),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = frame.sequenceNumber.toString(),
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Shot Type label on bottom right
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = frame.shotType.take(3).uppercase(),
                                fontSize = 8.sp,
                                color = Color.LightGray,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThumbnailSidebar(
    frames: List<StoryboardFrame>,
    selectedFrame: StoryboardFrame?,
    onFrameSelect: (StoryboardFrame) -> Unit,
    onCreateFrame: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Scenes", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
            IconButton(onClick = onCreateFrame, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Add Scene Card", tint = GoldPrimary)
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(frames) { frame ->
                val isSelected = frame.id == selectedFrame?.id
                val cachedPaths = remember(frame.drawingData) {
                    try {
                        val strokeList = DrawingSerializer.deserializeStrokes(frame.drawingData)
                        strokeList.map { stroke ->
                            val path = Path().apply {
                                if (stroke.points.isNotEmpty()) {
                                    moveTo(stroke.points[0].x * 0.18f, stroke.points[0].y * 0.18f)
                                    for (i in 1 until stroke.points.size) {
                                        lineTo(stroke.points[i].x * 0.18f, stroke.points[i].y * 0.18f)
                                    }
                                }
                            }
                            val color = safeParseColor(stroke.colorHex)
                            Triple(stroke, path, color)
                        }
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFrameSelect(frame) }
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) GoldPrimary else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) DarkGrayCard else Color.DarkGray.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                cachedPaths.forEach { (stroke, path, parsedColor) ->
                                    drawPath(
                                        path = path,
                                        color = parsedColor,
                                        style = Stroke(width = stroke.brushWidth * 0.18f)
                                    )
                                }
                            }

                            // Tiny index badge
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) GoldPrimary else Color.DarkGray)
                                    .align(Alignment.TopStart),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = frame.sequenceNumber.toString(),
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "#${frame.sequenceNumber} - ${frame.shotType}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) GoldPrimary else Color.White
                        )
                        if (frame.dialogue.isNotEmpty()) {
                            Text(
                                text = "\"${frame.dialogue}\"",
                                fontSize = 10.sp,
                                color = Color.LightGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CentralWorkstation(
    activeTab: Int,
    viewModel: CineViewModel,
    project: Project,
    frames: List<StoryboardFrame>,
    selectedFrame: StoryboardFrame?,
    isTablet: Boolean,
    onTabSelected: (Int) -> Unit
) {
    when (activeTab) {
        0 -> StoryboardSketchSection(viewModel, selectedFrame)
        1 -> AnimaticPlayerSection(viewModel, project, frames)
        2 -> ProfessionalTimelineSection(viewModel, project, frames, selectedFrame, onTabSelected)
        3 -> ProductionAndAiSection(viewModel, project, frames)
    }
}

@Composable
fun StoryboardSketchSection(
    viewModel: CineViewModel,
    selectedFrame: StoryboardFrame?
) {
    if (selectedFrame == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Brush, contentDescription = "Active editor", tint = Color.LightGray, modifier = Modifier.size(56.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("Select a scene card or tap 'Add Frame' to edit", color = Color.Gray, fontSize = 14.sp)
            }
        }
        return
    }

    var selectedColor by remember { mutableStateOf("#FFFFFF") }
    var brushWidth by remember { mutableStateOf(8f) }
    var isEraserActive by remember { mutableStateOf(false) }

    val strokes by viewModel.currentStrokes.collectAsState()

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Workspace Framing Info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Storyboard Canvas (Frame #${selectedFrame.sequenceNumber})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Shot Size: ${selectedFrame.shotType} • Camera: ${selectedFrame.cameraMovement}",
                    fontSize = 12.sp,
                    color = GoldPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.duplicateActiveFrame() },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkGrayCard, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate frame", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Duplicate ID", fontSize = 11.sp)
                }

                Button(
                    onClick = { viewModel.deleteActiveFrame() },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRedAccent.copy(alpha = 0.2f), contentColor = DangerRedAccent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Frame ID", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete Frame", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Interlock-able Drawing board with Cinematic Mask Aspect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black)
                .border(1.dp, Color.DarkGray, RoundedCornerShape(8.dp))
        ) {
            // Live Interactive Sketch Pad
            var currentStrokePoints by remember { mutableStateOf(emptyList<PointF>()) }

            val activeDrawingColor = if (isEraserActive) "#000000" else selectedColor
            val activeWidth = if (isEraserActive) 32f else brushWidth

            val cachedMainPaths = remember(strokes) {
                strokes.map { stroke ->
                    val path = Path().apply {
                        if (stroke.points.isNotEmpty()) {
                            moveTo(stroke.points[0].x, stroke.points[0].y)
                            for (i in 1 until stroke.points.size) {
                                lineTo(stroke.points[i].x, stroke.points[i].y)
                            }
                        }
                    }
                    val color = safeParseColor(stroke.colorHex)
                    Triple(stroke, path, color)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("drawing_canvas")
                    .pointerInput(isEraserActive, selectedColor, brushWidth) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentStrokePoints = listOf(PointF(offset.x, offset.y))
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentStrokePoints = currentStrokePoints + PointF(change.position.x, change.position.y)
                            },
                            onDragCancel = {
                                currentStrokePoints = emptyList()
                            },
                            onDragEnd = {
                                val pointsToSave = currentStrokePoints
                                if (pointsToSave.isNotEmpty()) {
                                    val newStroke = DrawingStroke(
                                        points = pointsToSave,
                                        colorHex = activeDrawingColor,
                                        brushWidth = activeWidth
                                    )
                                    viewModel.addDrawingStroke(newStroke)
                                    currentStrokePoints = emptyList()
                                }
                            }
                        )
                    }
            ) {
                // Draft Grid guidelines
                val gridAlpha = 0.12f
                val thirdW = size.width / 3
                val thirdH = size.height / 3

                // Rule of thirds lines
                drawLine(Color.White.copy(alpha = gridAlpha), start = Offset(thirdW, 0f), end = Offset(thirdW, size.height), strokeWidth = 1.dp.toPx())
                drawLine(Color.White.copy(alpha = gridAlpha), start = Offset(thirdW * 2, 0f), end = Offset(thirdW * 2, size.height), strokeWidth = 1.dp.toPx())
                drawLine(Color.White.copy(alpha = gridAlpha), start = Offset(0f, thirdH), end = Offset(size.width, thirdH), strokeWidth = 1.dp.toPx())
                drawLine(Color.White.copy(alpha = gridAlpha), start = Offset(0f, thirdH * 2), end = Offset(size.width, thirdH * 2), strokeWidth = 1.dp.toPx())

                // Draw solid committed vector pathways
                cachedMainPaths.forEach { (stroke, path, parsedColor) ->
                    drawPath(
                        path = path,
                        color = parsedColor,
                        style = Stroke(
                            width = stroke.brushWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Draw live temporary trail
                val livePoints = currentStrokePoints
                if (livePoints.isNotEmpty()) {
                    val activePath = Path().apply {
                        moveTo(livePoints[0].x, livePoints[0].y)
                        for (i in 1 until livePoints.size) {
                            lineTo(livePoints[i].x, livePoints[i].y)
                        }
                    }
                    drawPath(
                        path = activePath,
                        color = safeParseColor(activeDrawingColor),
                        style = Stroke(
                            width = activeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // Cinematic letterbox cropping masks overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        // Letterbox on Top (Cinema bars)
                        drawRect(
                            Color.Black.copy(alpha = 0.5f),
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height * 0.12f)
                        )
                        // Letterbox on Bottom
                        drawRect(
                            Color.Black.copy(alpha = 0.5f),
                            topLeft = Offset(0f, size.height * 0.88f),
                            size = Size(size.width, size.height * 0.12f)
                        )
                    }
            )

            // Dynamic camera targeting details
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "LETTERBOX OVERLAY ACTIVE",
                    fontSize = 9.sp,
                    color = GoldSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Sketchpad Tool Dock & Stencils
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Colors presets
            val palette = listOf("#FFFFFF", "#FFC107", "#42A5F5", "#EF5350", "#66BB6A", "#777777")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                palette.forEach { colorStr ->
                    val colorObj = safeParseColor(colorStr)
                    val isPicked = selectedColor == colorStr && !isEraserActive
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colorObj)
                            .border(
                                width = if (isPicked) 2.dp else 1.dp,
                                color = if (isPicked) GoldPrimary else Color.DarkGray,
                                shape = CircleShape
                            )
                            .clickable {
                                selectedColor = colorStr
                                isEraserActive = false
                            }
                    )
                }
            }

            // Brush sizes controls, Erase, Clear
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { isEraserActive = !isEraserActive },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isEraserActive) GoldPrimary else DarkGrayCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Chisel Eraser",
                        tint = if (isEraserActive) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.undoDrawingStroke() },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DarkGrayCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.Undo,
                        contentDescription = "Undo stroke",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.clearDrawingStrokes() },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DangerRedAccent.copy(alpha = 0.15f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear Canvas fully",
                        tint = DangerRedAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Prebuilt Cinematic Stencil Stampers
        Text(
            text = "Director's Composition Stencils (Tap to draw template)",
            fontSize = 11.sp,
            color = Color.LightGray,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val stencils = listOf(
                "Diver/Human" to {
                    // Generate basic human stick profile lines
                    val list = listOf(
                        DrawingStroke(listOf(PointF(150f, 80f), PointF(150f, 130f)), "#FFFFFF", 6f), // torso
                        DrawingStroke(listOf(PointF(150f, 100f), PointF(110f, 110f)), "#FFFFFF", 6f), // left arm
                        DrawingStroke(listOf(PointF(150f, 100f), PointF(190f, 110f)), "#FFFFFF", 6f), // right arm
                        DrawingStroke(listOf(PointF(150f, 130f), PointF(130f, 180f)), "#FFFFFF", 6f), // left leg
                        DrawingStroke(listOf(PointF(150f, 130f), PointF(170f, 180f)), "#FFFFFF", 6f), // right leg
                        // Head circle details (4 discrete points modeling a circle)
                        DrawingStroke(listOf(PointF(135f, 65f), PointF(165f, 65f), PointF(165f, 80f), PointF(135f, 80f), PointF(135f, 65f)), "#FFFFFF", 6f)
                    )
                    list.forEach { viewModel.addDrawingStroke(it) }
                    Toast.makeText(context, "Added Character Outline on Stage", Toast.LENGTH_SHORT).show()
                },
                "Camera Arrow" to {
                    val arrow = listOf(
                        DrawingStroke(listOf(PointF(40f, 105f), PointF(240f, 105f)), GoldPrimary.toHexString(), 6f),
                        DrawingStroke(listOf(PointF(210f, 85f), PointF(240f, 105f), PointF(210f, 125f)), GoldPrimary.toHexString(), 6f)
                    )
                    arrow.forEach { viewModel.addDrawingStroke(it) }
                },
                "Underwater Vault" to {
                    val structure = listOf(
                        DrawingStroke(listOf(PointF(50f, 180f), PointF(50f, 90f), PointF(250f, 90f), PointF(250f, 180f)), "#42A5F5", 6f),
                        DrawingStroke(listOf(PointF(50f, 90f), PointF(150f, 40f), PointF(250f, 90f)), "#42A5F5", 6f),
                        DrawingStroke(listOf(PointF(110f, 180f), PointF(110f, 130f), PointF(190f, 130f), PointF(190f, 180f)), "#EF5350", 6f)
                    )
                    structure.forEach { viewModel.addDrawingStroke(it) }
                },
                "Landscape Sun" to {
                    val sun = listOf(
                        DrawingStroke(listOf(PointF(120f, 140f), PointF(180f, 140f)), "#FFC107", 6f),
                        // Half dome
                        DrawingStroke(listOf(PointF(120f, 140f), PointF(130f, 100f), PointF(150f, 85f), PointF(170f, 100f), PointF(180f, 140f)), "#FFC107", 6f)
                    )
                    sun.forEach { viewModel.addDrawingStroke(it) }
                }
            )

            stencils.forEach { (name, action) ->
                AssistChip(
                    onClick = action,
                    label = { Text(name, fontSize = 10.sp, color = Color.White) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = DarkGrayCard)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Foley SFX & Scene attributes inputs
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkGraySurface),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Film Dialogue & Action Settings",
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                var localDialogue by remember(selectedFrame.id) { mutableStateOf(selectedFrame.dialogue) }
                LaunchedEffect(localDialogue) {
                    if (localDialogue != selectedFrame.dialogue) {
                        delay(400)
                        viewModel.updateFrameProperties(
                            dialogue = localDialogue,
                            description = selectedFrame.description,
                            shotType = selectedFrame.shotType,
                            cameraMovement = selectedFrame.cameraMovement,
                            durationMs = selectedFrame.durationMs,
                            transitionType = selectedFrame.transitionType,
                            audioPreset = selectedFrame.audioPreset,
                            volume = selectedFrame.audioVolume
                        )
                    }
                }

                var localDescription by remember(selectedFrame.id) { mutableStateOf(selectedFrame.description) }
                LaunchedEffect(localDescription) {
                    if (localDescription != selectedFrame.description) {
                        delay(400)
                        viewModel.updateFrameProperties(
                            dialogue = selectedFrame.dialogue,
                            description = localDescription,
                            shotType = selectedFrame.shotType,
                            cameraMovement = selectedFrame.cameraMovement,
                            durationMs = selectedFrame.durationMs,
                            transitionType = selectedFrame.transitionType,
                            audioPreset = selectedFrame.audioPreset,
                            volume = selectedFrame.audioVolume
                        )
                    }
                }

                OutlinedTextField(
                    value = localDialogue,
                    onValueChange = { localDialogue = it },
                    label = { Text("Dialogue Line") },
                    placeholder = { Text("e.g., \"We are running out of search light!\"") },
                    modifier = Modifier.fillMaxWidth().testTag("dialogue_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary)
                )

                OutlinedTextField(
                    value = localDescription,
                    onValueChange = { localDescription = it },
                    label = { Text("Visual Action Description") },
                    placeholder = { Text("Describe composition detail, character motion...") },
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary)
                )

                // Dropdowns or selectors for Frame specifications
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Shot Type selection buttons row
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Framing Shot", fontSize = 11.sp, color = Color.LightGray, modifier = Modifier.padding(bottom = 4.dp))
                        val options = listOf("Wide", "Medium", "Close-up", "Detail")
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            Button(
                                onClick = { expanded = true },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkGrayCard, contentColor = Color.White),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(selectedFrame.shotType, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.background(DarkGrayCard)
                            ) {
                                val allShots = listOf("Close-Up", "Extreme Close-Up", "Medium Shot", "Wide Shot", "Extreme Wide Shot", "Over-the-shoulder")
                                allShots.forEach { shot ->
                                    DropdownMenuItem(
                                        text = { Text(shot, color = Color.White) },
                                        onClick = {
                                            viewModel.updateFrameProperties(
                                                dialogue = selectedFrame.dialogue,
                                                description = selectedFrame.description,
                                                shotType = shot,
                                                cameraMovement = selectedFrame.cameraMovement,
                                                durationMs = selectedFrame.durationMs,
                                                transitionType = selectedFrame.transitionType,
                                                audioPreset = selectedFrame.audioPreset,
                                                volume = selectedFrame.audioVolume
                                            )
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Camera Movement
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Motion Type", fontSize = 11.sp, color = Color.LightGray, modifier = Modifier.padding(bottom = 4.dp))
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            Button(
                                onClick = { expanded = true },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkGrayCard, contentColor = Color.White),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(selectedFrame.cameraMovement, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.background(DarkGrayCard)
                            ) {
                                val movements = listOf("Static", "Pan", "Tilt", "Zoom", "Dolly", "Handheld")
                                movements.forEach { mov ->
                                    DropdownMenuItem(
                                        text = { Text(mov, color = Color.White) },
                                        onClick = {
                                            viewModel.updateFrameProperties(
                                                dialogue = selectedFrame.dialogue,
                                                description = selectedFrame.description,
                                                shotType = selectedFrame.shotType,
                                                cameraMovement = mov,
                                                durationMs = selectedFrame.durationMs,
                                                transitionType = selectedFrame.transitionType,
                                                audioPreset = selectedFrame.audioPreset,
                                                volume = selectedFrame.audioVolume
                                            )
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Audio presets picker & duration slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio / Foley Preset", fontSize = 11.sp, color = Color.LightGray, modifier = Modifier.padding(bottom = 4.dp))
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            Button(
                                onClick = { expanded = true },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkGrayCard, contentColor = Color.White),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(selectedFrame.audioPreset, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.background(DarkGrayCard)
                            ) {
                                val presets = listOf("Silence", "Windy Soundscape", "Eerie Tension", "Action Pulse", "Cinematic Pad", "Deep Water Hum", "Dramatic Strings")
                                presets.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p, color = Color.White) },
                                        onClick = {
                                            viewModel.updateFrameProperties(
                                                dialogue = selectedFrame.dialogue,
                                                description = selectedFrame.description,
                                                shotType = selectedFrame.shotType,
                                                cameraMovement = selectedFrame.cameraMovement,
                                                durationMs = selectedFrame.durationMs,
                                                transitionType = selectedFrame.transitionType,
                                                audioPreset = p,
                                                volume = selectedFrame.audioVolume
                                            )
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Duration ms
                    Column(modifier = Modifier.weight(1f)) {
                        var localDurationMs by remember(selectedFrame.id) { mutableStateOf(selectedFrame.durationMs.toFloat()) }
                        val formattedDuration = String.format("%.1f", localDurationMs / 1000f)
                        Text("Frame Duration: ${formattedDuration}s", fontSize = 11.sp, color = Color.LightGray, modifier = Modifier.padding(bottom = 4.dp))
                        Slider(
                            value = localDurationMs,
                            onValueChange = { localDurationMs = it },
                            onValueChangeFinished = {
                                viewModel.updateFrameProperties(
                                    dialogue = selectedFrame.dialogue,
                                    description = selectedFrame.description,
                                    shotType = selectedFrame.shotType,
                                    cameraMovement = selectedFrame.cameraMovement,
                                    durationMs = localDurationMs.toLong(),
                                    transitionType = selectedFrame.transitionType,
                                    audioPreset = selectedFrame.audioPreset,
                                    volume = selectedFrame.audioVolume
                                )
                            },
                            valueRange = 500f..8000f,
                            steps = 15,
                            colors = SliderDefaults.colors(activeTrackColor = GoldPrimary, thumbColor = GoldPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimaticPlayerSection(
    viewModel: CineViewModel,
    project: Project,
    frames: List<StoryboardFrame>
) {
    if (frames.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No frames added to this project film yet.", color = Color.Gray)
        }
        return
    }

    val isPlaying by viewModel.isPlayingAnimatic.collectAsState()
    val frameIndex by viewModel.currentPlayFrameIndex.collectAsState()
    val playTimeMs by viewModel.playTimeElapsedMs.collectAsState()

    val context = LocalContext.current

    val currentActivePlaybackFrame = if (frameIndex in frames.indices) frames[frameIndex] else frames[0]
    val cachedPaths = remember(currentActivePlaybackFrame.id, currentActivePlaybackFrame.drawingData) {
        try {
            val strokeList = DrawingSerializer.deserializeStrokes(currentActivePlaybackFrame.drawingData)
            strokeList.map { stroke ->
                val path = Path().apply {
                    if (stroke.points.isNotEmpty()) {
                        moveTo(stroke.points[0].x * 1.5f, stroke.points[0].y * 1.2f)
                        for (i in 1 until stroke.points.size) {
                            lineTo(stroke.points[i].x * 1.5f, stroke.points[i].y * 1.2f)
                        }
                    }
                }
                val color = safeParseColor(stroke.colorHex)
                Triple(stroke, path, color)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ANIMATIC THEATER SEQUENCE",
            color = GoldPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Large Premium Cinematic Screen Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .shadow(12.dp, shape = RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Color.Black)
                .border(BorderStroke(1.dp, StudioBorder), RoundedCornerShape(28.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                // Paint active playback sketch
                cachedPaths.forEach { (stroke, path, parsedColor) ->
                    drawPath(
                        path = path,
                        color = parsedColor,
                        style = Stroke(width = stroke.brushWidth * 1.5f)
                    )
                }
            }

            // Subtitles block overlay
            if (currentActivePlaybackFrame.dialogue.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = currentActivePlaybackFrame.dialogue,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Top letterbox detailing index/timecode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SCENE ${currentActivePlaybackFrame.sequenceNumber} OF ${frames.size} [${currentActivePlaybackFrame.shotType}]",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold
                )

                // Simulated active timecode counter
                val frameTimecode = String.format("00:%02d:%02d", (playTimeMs / 1000), (playTimeMs % 1000) / 10)
                Text(
                    text = frameTimecode,
                    fontSize = 12.sp,
                    color = GoldSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Foley audio / Atmosphere metadata banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkGrayCard)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Audiotrack, contentDescription = "Active Sound Presets", tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = "Active Foley Soundscape", fontSize = 11.sp, color = Color.Gray)
                        Text(text = currentActivePlaybackFrame.audioPreset, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Text(
                    text = "Vol: ${(currentActivePlaybackFrame.audioVolume * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = GoldSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Transport Controller Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { 
                    viewModel.selectPlayFrameIndex(0) 
                },
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DarkGrayCard)
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Rewind to First", tint = Color.White)
            }

            FloatingActionButton(
                onClick = { viewModel.togglePlayAnimatic() },
                containerColor = GoldPrimary,
                contentColor = Color.Black,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .size(64.dp)
                    .shadow(8.dp, CircleShape)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause sequence" else "Play sequential animatic film strip",
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = {
                    val next = (frameIndex + 1) % frames.size
                    viewModel.selectPlayFrameIndex(next)
                },
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DarkGrayCard)
            ) {
                Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Skip Scene Forward", tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Frames index tracker pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            frames.forEachIndexed { i, f ->
                val iv = i == frameIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (iv) GoldPrimary else Color.DarkGray)
                        .clickable { viewModel.selectPlayFrameIndex(i) }
                )
            }
        }
    }
}

// Visual track-layered timeline representation of movie sequence editing
@Composable
fun ProfessionalTimelineSection(
    viewModel: CineViewModel,
    project: Project,
    frames: List<StoryboardFrame>,
    selectedFrame: StoryboardFrame?,
    onTabSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Professional Timeline Sequencer",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Slice frame lengths, shift scene segments, adjust multi-layer volume levels",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Button(
                onClick = { viewModel.createEmptyFrame() },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Cut Clip")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Insert Scene Clip", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Studio Multi-Track Board
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = StudioTimelineBg),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Track 1: Vision / Storyboard sketches list
                TrackRowContainer(label = "VIDEO / SKETCH TRACK") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(frames) { index, frame ->
                            val isChosen = frame.id == selectedFrame?.id
                            val cachedPaths = remember(frame.drawingData) {
                                try {
                                    val strokeList = DrawingSerializer.deserializeStrokes(frame.drawingData)
                                    strokeList.map { stroke ->
                                        val path = Path().apply {
                                            if (stroke.points.isNotEmpty()) {
                                                moveTo(stroke.points[0].x * 0.16f, stroke.points[0].y * 0.16f)
                                                for (i in 1 until stroke.points.size) {
                                                    lineTo(stroke.points[i].x * 0.16f, stroke.points[i].y * 0.16f)
                                                }
                                            }
                                        }
                                        val color = safeParseColor(stroke.colorHex)
                                        Triple(stroke, path, color)
                                    }
                                } catch (e: Exception) {
                                    emptyList()
                                }
                            }
                            Card(
                                modifier = Modifier
                                    .size(width = 110.dp, height = 75.dp)
                                    .border(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) GoldPrimary else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { viewModel.selectFrame(frame) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChosen) DarkGrayCard else Color.DarkGray.copy(alpha = 0.6f)
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    // Visual layout of thumbnail sketch
                                    Canvas(modifier = Modifier.fillMaxSize().padding(1.dp)) {
                                        cachedPaths.forEach { (stroke, path, parsedColor) ->
                                            drawPath(
                                                path = path,
                                                color = parsedColor,
                                                style = Stroke(width = stroke.brushWidth * 0.16f)
                                            )
                                        }
                                    }

                                    // Tag
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .background(Color.Black.copy(alpha = 0.7f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Clip ${frame.sequenceNumber} (${(frame.durationMs / 1000f)}s)",
                                            fontSize = 8.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Track 2: Dialogue Overlay Timeline Blocks
                TrackRowContainer(label = "DIALOGUE / SCREENPLAY TRACK") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(frames) { index, frame ->
                            val isChosen = frame.id == selectedFrame?.id
                            Box(
                                modifier = Modifier
                                    .size(width = 110.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isChosen) GoldSecondary.copy(alpha = 0.2f) else SoftGreenAccent.copy(alpha = 0.1f))
                                    .border(
                                        width = if (isChosen) 1.dp else 0.5.dp,
                                        color = if (isChosen) GoldSecondary else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { viewModel.selectFrame(frame) }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (frame.dialogue.isNotEmpty()) "\"${frame.dialogue}\"" else "[Silence]",
                                    fontSize = 10.sp,
                                    color = if (isChosen) GoldPrimary else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Track 3: Atmosphere Sound / Foley Layers
                TrackRowContainer(label = "FOLEY & MUSIC TRACK") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(frames) { index, frame ->
                            val isChosen = frame.id == selectedFrame?.id
                            Box(
                                modifier = Modifier
                                    .size(width = 110.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isChosen) GoldSecondary.copy(alpha = 0.2f) else SlateBlueAccent.copy(alpha = 0.1f))
                                    .border(
                                        width = if (isChosen) 1.dp else 0.5.dp,
                                        color = if (isChosen) SlateBlueAccent else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { viewModel.selectFrame(frame) }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = frame.audioPreset,
                                    fontSize = 10.sp,
                                    color = Color.LightGray,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Audio Waveform Editor Bar (direct layout of the HTML theme spec)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioSurface)
                        .border(BorderStroke(1.dp, StudioBorder), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Atmosphere voiceover mic overlay",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    // Custom Waveform nodes
                    Row(
                        modifier = Modifier.weight(1f).height(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        val heights = listOf(8, 16, 22, 12, 18, 24, 14, 20, 6, 12, 10, 16, 8, 14, 4, 18, 22, 10, 16, 12, 20, 8, 14, 6)
                        heights.forEach { h ->
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(h.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(PrimaryPurple)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        val heightsDark = listOf(8, 16, 10, 18, 6, 12, 4, 14, 8)
                        heightsDark.forEach { h ->
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(h.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(StudioBorder)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))
                    
                    // FX badge button
                    Box(
                        modifier = Modifier
                            .border(BorderStroke(1.dp, PrimaryPurple), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "FX",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(DangerRedAccent)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "REC AUDIO",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFCAC4D0)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Divider(color = StudioBorder, thickness = 1.dp)

                // Clip Inspector Controls
                if (selectedFrame != null) {
                    Text(
                        text = "Clip Inspector Line (Scene #${selectedFrame.sequenceNumber})",
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            var timelineDurationMs by remember(selectedFrame.id) { mutableStateOf(selectedFrame.durationMs.toFloat()) }
                            val formattedDuration = String.format("%.1f", timelineDurationMs / 1000f)
                            Text(
                                text = "Adjust Clip Duration: ${formattedDuration}s",
                                fontSize = 11.sp,
                                color = Color.White
                            )
                            Slider(
                                value = timelineDurationMs,
                                onValueChange = { timelineDurationMs = it },
                                onValueChangeFinished = {
                                    viewModel.updateFrameProperties(
                                        dialogue = selectedFrame.dialogue,
                                        description = selectedFrame.description,
                                        shotType = selectedFrame.shotType,
                                        cameraMovement = selectedFrame.cameraMovement,
                                        durationMs = timelineDurationMs.toLong(),
                                        transitionType = selectedFrame.transitionType,
                                        audioPreset = selectedFrame.audioPreset,
                                        volume = selectedFrame.audioVolume
                                    )
                                },
                                valueRange = 500f..8000f,
                                colors = SliderDefaults.colors(activeTrackColor = GoldPrimary, thumbColor = GoldPrimary)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Camera Transition: '" + selectedFrame.transitionType + "'",
                                fontSize = 11.sp,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            var expanded by remember { mutableStateOf(false) }
                            Box {
                                Button(
                                    onClick = { expanded = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = DarkGrayCard, contentColor = Color.White),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(selectedFrame.transitionType, fontSize = 11.sp)
                                }
                                DropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false },
                                    modifier = Modifier.background(DarkGrayCard)
                                ) {
                                    val transitions = listOf("Cut", "Fade", "Cross Dissolve")
                                    transitions.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t, color = Color.White) },
                                            onClick = {
                                                viewModel.updateFrameProperties(
                                                    dialogue = selectedFrame.dialogue,
                                                    description = selectedFrame.description,
                                                    shotType = selectedFrame.shotType,
                                                    cameraMovement = selectedFrame.cameraMovement,
                                                    durationMs = selectedFrame.durationMs,
                                                    transitionType = t,
                                                    audioPreset = selectedFrame.audioPreset,
                                                    volume = selectedFrame.audioVolume
                                                )
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { onTabSelected(0) }, // Jump to design tab
                            colors = ButtonDefaults.buttonColors(containerColor = DarkGrayCard),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.Brush, contentDescription = "Edit canvas")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Brush Canvas", fontSize = 11.sp)
                        }

                        Button(
                            onClick = { onTabSelected(1) }, // Jump to playback animatic
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play timeline clip")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Watch Sequence", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrackRowContainer(
    label: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.LightGray,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.4f))
                .border(BorderStroke(0.5.dp, StudioBorder), RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            content()
        }
    }
}

@Composable
fun ProductionAndAiSection(
    viewModel: CineViewModel,
    project: Project,
    frames: List<StoryboardFrame>
) {
    val aiPrompt by viewModel.aiPromptInput.collectAsState()
    val isGenAI by viewModel.isGeneratingAI.collectAsState()
    val aiError by viewModel.aiErrorLog.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // AI Co-Director Title
        Text(
            text = "AI Co-Director Assistant (Gemini)",
            color = GoldPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Text(
            text = "Draft dialogues, cinematic compositions, and structure full screenplays securely. Type an outline of your film pitch, and Gemini will generate a 5-scene storyboard layout instantly!",
            fontSize = 13.sp,
            color = Color.LightGray
        )

        OutlinedTextField(
            value = aiPrompt,
            onValueChange = { viewModel.setAiPromptInput(it) },
            label = { Text("AI Storyboard Idea Pitch") },
            placeholder = { Text("e.g. A pilot crash-lands in an oasis populated with clockwork mechanical birds.") },
            modifier = Modifier.fillMaxWidth().height(100.dp).testTag("ai_prompt_input"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary)
        )

        if (aiError != null) {
            Text(
                text = "Assistant Feedback:\n" + aiError,
                color = DangerRedAccent,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DangerRedAccent.copy(alpha = 0.1f))
                    .border(1.dp, DangerRedAccent)
                    .padding(12.dp)
            )
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (aiPrompt.trim().isNotEmpty()) {
                        viewModel.generateProjectStoryboardWithAI(aiPrompt)
                    } else {
                        Toast.makeText(context, "Please enter a valid story pitch", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = !isGenAI,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isGenAI) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Scriptwriting & Framing with Gemini...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Call AI")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate Full 5-Scene Storyboard Sequence", fontWeight = FontWeight.Bold)
                }
            }
        }

        Divider(color = Color.DarkGray)

        // Film Render / Export pipeline controls
        Text(
            text = "Export Master Tape Bundle",
            color = GoldPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Text(
            text = "Export the interactive storyboard timeline and animatics. The sequence will undergo GPU rendering multiplexing at 24 fps with subtitle dialog rendering, custom atmospheric foley synthesis, and H.264 file packaging.",
            fontSize = 13.sp,
            color = Color.LightGray
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(DarkGraySurface)
                .border(2.dp, SoftGreenAccent.copy(alpha = 0.6f))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Film Package Specifications:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(text = "• Container Name: " + project.title.lowercase().replace(" ", "_") + ".mp4", color = Color.Gray, fontSize = 12.sp)
                Text(text = "• Multiplexing Rate: 24 fps master sequence timeline", color = Color.Gray, fontSize = 12.sp)
                Text(text = "• Video Resolution: " + if (project.aspectRatio == "16:9") "1920x1080 Widescreen" else "Anamorphic Format Scope Ratio " + project.aspectRatio, color = Color.Gray, fontSize = 12.sp)
                Text(text = "• Subtitles & Foley integration layers initialized: TRUE", color = Color.Gray, fontSize = 12.sp)
                
                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        viewModel.startVideoExport(project, frames)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SoftGreenAccent, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Package roll")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Render and Save Movie directly to Storage", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ExportProgressOverlay(viewModel: CineViewModel) {
    val progress by viewModel.exportProgress.collectAsState()
    val logs by viewModel.exportLogs.collectAsState()

    val listState = remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable { /* Block gestures */ },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .shadow(16.dp, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrayCard)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "CineStoryboard GPU Render Pipeline",
                    color = GoldPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                CustomVideoProgressBar(progress = progress)

                Text(
                    text = String.format("Overall encoding status: %.0f%% complete", progress * 100f),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Render Logger scrollable terminal block
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black)
                        .border(1.dp, Color.DarkGray)
                        .padding(8.dp)
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(logs) { log ->
                            Text(
                                text = log,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = if (log.contains("finished") || log.contains("Successfully")) SoftGreenAccent else Color.LightGray,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }

                if (progress >= 1.0f) {
                    Button(
                        onClick = { viewModel.dismissExport() },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Dismiss and Return to Editor", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomVideoProgressBar(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.DarkGray)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(GoldPrimary, SoftGreenAccent)
                    )
                )
        )
    }
}

// Convert Color object back to Hex for vector storage (ARGB)
fun Color.toHexString(): String {
    return String.format("#%06X", 0xFFFFFF and this.toArgb())
}
