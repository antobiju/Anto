package com.example.ui

import android.app.Application
import android.graphics.PointF
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

class CineViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "CineViewModel"
    private val repository: CineRepository
    private val audioSynth = CineAudioSynth()

    init {
        val database = CineDatabase.getDatabase(application)
        repository = CineRepository(database.cineDao())
    }

    // Projects list Flow
    val allProjects: StateFlow<List<Project>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current Project selection
    private val _selectedProject = MutableStateFlow<Project?>(null)
    val selectedProject: StateFlow<Project?> = _selectedProject.asStateFlow()

    // Storyboard frames for the current selected project
    val currentProjectFrames: StateFlow<List<StoryboardFrame>> = _selectedProject
        .flatMapLatest { project ->
            if (project != null) {
                repository.getFramesForProject(project.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Currently edited storyboard frame
    private val _selectedFrame = MutableStateFlow<StoryboardFrame?>(null)
    val selectedFrame: StateFlow<StoryboardFrame?> = _selectedFrame.asStateFlow()

    // Active Sketchpad Strokes
    private val _currentStrokes = MutableStateFlow<List<DrawingStroke>>(emptyList())
    val currentStrokes: StateFlow<List<DrawingStroke>> = _currentStrokes.asStateFlow()

    // Undo stack for Sketchpad
    private val strokeUndoStack = mutableListOf<List<DrawingStroke>>()

    // Playback Animatic states
    private val _isPlayingAnimatic = MutableStateFlow(false)
    val isPlayingAnimatic: StateFlow<Boolean> = _isPlayingAnimatic.asStateFlow()

    private val _currentPlayFrameIndex = MutableStateFlow(0)
    val currentPlayFrameIndex: StateFlow<Int> = _currentPlayFrameIndex.asStateFlow()

    private val _playTimeElapsedMs = MutableStateFlow(0L)
    val playTimeElapsedMs: StateFlow<Long> = _playTimeElapsedMs.asStateFlow()

    // Export progress/queue simulator
    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportProgress = MutableStateFlow(0.0f)
    val exportProgress: StateFlow<Float> = _exportProgress.asStateFlow()

    private val _exportLogs = MutableStateFlow<List<String>>(emptyList())
    val exportLogs: StateFlow<List<String>> = _exportLogs.asStateFlow()

    // AI Generator states
    private val _aiPromptInput = MutableStateFlow("")
    val aiPromptInput: StateFlow<String> = _aiPromptInput.asStateFlow()

    private val _isGeneratingAI = MutableStateFlow(false)
    val isGeneratingAI: StateFlow<Boolean> = _isGeneratingAI.asStateFlow()

    private val _aiErrorLog = MutableStateFlow<String?>(null)
    val aiErrorLog: StateFlow<String?> = _aiErrorLog.asStateFlow()

    private var playbackJob: Job? = null
    private var selectFrameJob: Job? = null

    // Project selection
    fun selectProject(project: Project?) {
        viewModelScope.launch {
            _selectedProject.value = project
            stopAnimatic()
            if (project != null) {
                // Focus on first frame if possible
                val frames = repository.getFramesForProject(project.id).firstOrNull() ?: emptyList()
                if (frames.isNotEmpty()) {
                    selectFrame(frames[0])
                } else {
                    selectFrame(null)
                }
            } else {
                selectFrame(null)
            }
        }
    }

    // Storyboard frame selection & loading its sketchpad data
    fun selectFrame(frame: StoryboardFrame?) {
        _selectedFrame.value = frame
        selectFrameJob?.cancel()
        if (frame != null) {
            selectFrameJob = viewModelScope.launch {
                val strokes = withContext(Dispatchers.Default) {
                    DrawingSerializer.deserializeStrokes(frame.drawingData)
                }
                _currentStrokes.value = strokes
                strokeUndoStack.clear()
            }
        } else {
            _currentStrokes.value = emptyList()
            strokeUndoStack.clear()
        }
    }

    // Sketchpad: Add stroke
    fun addDrawingStroke(stroke: DrawingStroke) {
        val currentList = _currentStrokes.value
        strokeUndoStack.add(currentList)
        val updated = currentList + stroke
        _currentStrokes.value = updated
        saveStrokesToActiveFrame(updated)
    }

    // Sketchpad: Undo
    fun undoDrawingStroke() {
        if (strokeUndoStack.isNotEmpty()) {
            val prev = strokeUndoStack.removeAt(strokeUndoStack.size - 1)
            _currentStrokes.value = prev
            saveStrokesToActiveFrame(prev)
        }
    }

    // Sketchpad: Clear
    fun clearDrawingStrokes() {
        val currentList = _currentStrokes.value
        strokeUndoStack.add(currentList)
        _currentStrokes.value = emptyList()
        saveStrokesToActiveFrame(emptyList())
    }

    private fun saveStrokesToActiveFrame(strokes: List<DrawingStroke>) {
        val activeFrame = _selectedFrame.value ?: return
        viewModelScope.launch(Dispatchers.Default) {
            val serialized = DrawingSerializer.serializeStrokes(strokes)
            val updatedFrame = activeFrame.copy(drawingData = serialized)
            withContext(Dispatchers.Main) {
                _selectedFrame.value = updatedFrame
            }
            repository.updateFrame(updatedFrame)
        }
    }

    // Project Actions: Create, Update, Delete
    fun createProject(title: String, synopsis: String, aspectRatio: String = "16:9") {
        viewModelScope.launch(Dispatchers.IO) {
            val newProj = Project(
                title = title,
                synopsis = synopsis,
                aspectRatio = aspectRatio
            )
            val projectId = repository.insertProject(newProj).toInt()
            
            // Create a default first frame
            val defaultFrame = StoryboardFrame(
                projectId = projectId,
                sequenceNumber = 1,
                dialogue = "Fade in. Describe the opening shot...",
                description = "Outline of the environment and setting...",
                shotType = "Wide Shot"
            )
            repository.insertFrame(defaultFrame)

            withContext(Dispatchers.Main) {
                // Select the new project automatically
                val savedProj = newProj.copy(id = projectId)
                selectProject(savedProj)
            }
        }
    }

    fun updateProjectTitleAndSynopsis(projectId: Int, title: String, synopsis: String, aspectRatio: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getProjectById(projectId)
            if (existing != null) {
                val updated = existing.copy(title = title, synopsis = synopsis, aspectRatio = aspectRatio)
                repository.updateProject(updated)
                withContext(Dispatchers.Main) {
                    if (_selectedProject.value?.id == projectId) {
                        _selectedProject.value = updated
                    }
                }
            }
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteProjectById(project.id)
            withContext(Dispatchers.Main) {
                if (_selectedProject.value?.id == project.id) {
                    selectProject(null)
                }
            }
        }
    }

    // Storyboard Frame Actions: Create, Update, Delete
    fun createEmptyFrame() {
        val project = _selectedProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val frames = currentProjectFrames.value
            val nextSequence = (frames.maxOfOrNull { it.sequenceNumber } ?: 0) + 1
            val newFrame = StoryboardFrame(
                projectId = project.id,
                sequenceNumber = nextSequence,
                dialogue = "",
                description = "Frame $nextSequence production details.",
                shotType = "Medium Shot"
            )
            val frameId = repository.insertFrame(newFrame).toInt()
            withContext(Dispatchers.Main) {
                selectFrame(newFrame.copy(id = frameId))
            }
        }
    }

    fun updateFrameProperties(
        dialogue: String,
        description: String,
        shotType: String,
        cameraMovement: String,
        durationMs: Long,
        transitionType: String,
        audioPreset: String,
        volume: Float
    ) {
        val activeFrame = _selectedFrame.value ?: return
        val updated = activeFrame.copy(
            dialogue = dialogue,
            description = description,
            shotType = shotType,
            cameraMovement = cameraMovement,
            durationMs = durationMs,
            transitionType = transitionType,
            audioPreset = audioPreset,
            audioVolume = volume
        )
        _selectedFrame.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateFrame(updated)
        }
    }

    fun deleteActiveFrame() {
        val activeFrame = _selectedFrame.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteFrame(activeFrame)
            withContext(Dispatchers.Main) {
                val frames = currentProjectFrames.value.filter { it.id != activeFrame.id }
                if (frames.isNotEmpty()) {
                    selectFrame(frames[0])
                } else {
                    selectFrame(null)
                }
            }
        }
    }

    fun duplicateActiveFrame() {
        val activeFrame = _selectedFrame.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val frames = currentProjectFrames.value
            val nextSequence = (frames.maxOfOrNull { it.sequenceNumber } ?: 0) + 1
            val dup = activeFrame.copy(
                id = 0, // autoGenerate
                sequenceNumber = nextSequence
            )
            val id = repository.insertFrame(dup).toInt()
            withContext(Dispatchers.Main) {
                selectFrame(dup.copy(id = id))
            }
        }
    }

    fun setAiPromptInput(prompt: String) {
        _aiPromptInput.value = prompt
    }

    // Gemini API integration - storyboard outline generation
    fun generateProjectStoryboardWithAI(promptIdea: String) {
        val project = _selectedProject.value ?: return
        viewModelScope.launch {
            _isGeneratingAI.value = true
            _aiErrorLog.value = null
            
            when (val result = GeminiService.generateStoryboard(promptIdea)) {
                is StoryboardGenerationResult.Success -> {
                    withContext(Dispatchers.IO) {
                        // Clear existing frames for this project or adjust sequences
                        val existingFrames = currentProjectFrames.value
                        for (frame in existingFrames) {
                            repository.deleteFrame(frame)
                        }

                        // Insert the 5 generated frames sequentially
                        result.frames.forEachIndexed { index, gen ->
                            val frame = StoryboardFrame(
                                projectId = project.id,
                                sequenceNumber = index + 1,
                                dialogue = gen.dialogue,
                                description = gen.description,
                                shotType = gen.shotType,
                                cameraMovement = gen.cameraMovement,
                                durationMs = gen.durationMs,
                                transitionType = gen.transitionType,
                                audioPreset = gen.audioPreset,
                                audioVolume = 0.6f
                            )
                            repository.insertFrame(frame)
                        }
                    }
                    _isGeneratingAI.value = false
                    // Reload & select first frame
                    val updatedFrames = currentProjectFrames.value
                    if (updatedFrames.isNotEmpty()) {
                        selectFrame(updatedFrames[0])
                    }
                }
                is StoryboardGenerationResult.Error -> {
                    _isGeneratingAI.value = false
                    _aiErrorLog.value = result.message
                }
            }
        }
    }

    // Animatic Engine controls (Playback)
    fun togglePlayAnimatic() {
        if (_isPlayingAnimatic.value) {
            stopAnimatic()
        } else {
            startAnimatic()
        }
    }

    private fun startAnimatic() {
        val frames = currentProjectFrames.value
        if (frames.isEmpty()) return
        
        _isPlayingAnimatic.value = true
        _currentPlayFrameIndex.value = 0
        _playTimeElapsedMs.value = 0L

        audioSynth.start()
        val firstFrame = frames[0]
        audioSynth.setPreset(firstFrame.audioPreset, firstFrame.audioVolume)

        playbackJob = viewModelScope.launch {
            try {
                while (_isPlayingAnimatic.value) {
                    val currentFrames = currentProjectFrames.value
                    if (currentFrames.isEmpty()) {
                        stopAnimatic()
                        break
                    }
                    val rawIndex = _currentPlayFrameIndex.value
                    val index = if (rawIndex in currentFrames.indices) rawIndex else 0
                    _currentPlayFrameIndex.value = index
                    
                    val currentFrame = currentFrames[index]
                    val duration = currentFrame.durationMs.coerceAtLeast(500L)
                    
                    // Track relative timing inside active frame
                    val tickMs = 50L
                    var elapsed = 0L
                    while (elapsed < duration && _isPlayingAnimatic.value) {
                        delay(tickMs)
                        elapsed += tickMs
                        _playTimeElapsedMs.value = elapsed
                    }

                    if (!_isPlayingAnimatic.value) break

                    val latestFrames = currentProjectFrames.value
                    if (latestFrames.isEmpty()) {
                        stopAnimatic()
                        break
                    }

                    // Move to next frame or loop
                    val nextIndex = _currentPlayFrameIndex.value + 1
                    if (nextIndex < latestFrames.size) {
                        _currentPlayFrameIndex.value = nextIndex
                        _playTimeElapsedMs.value = 0L
                        val nextFrame = latestFrames[nextIndex]
                        audioSynth.setPreset(nextFrame.audioPreset, nextFrame.audioVolume)
                        withContext(Dispatchers.Main) {
                            selectFrame(nextFrame)
                        }
                    } else {
                        // Loop back to beginning
                        _currentPlayFrameIndex.value = 0
                        _playTimeElapsedMs.value = 0L
                        val loopFrame = latestFrames[0]
                        audioSynth.setPreset(loopFrame.audioPreset, loopFrame.audioVolume)
                        withContext(Dispatchers.Main) {
                            selectFrame(loopFrame)
                        }
                    }
                }
            } catch (e: CancellationException) {
                // simple cancel
            } catch (e: Exception) {
                Log.e(TAG, "Error in playback job loop", e)
                stopAnimatic()
            }
        }
    }

    fun stopAnimatic() {
        _isPlayingAnimatic.value = false
        playbackJob?.cancel()
        playbackJob = null
        _playTimeElapsedMs.value = 0L
        audioSynth.stop()
    }

    fun selectPlayFrameIndex(index: Int) {
        val frames = currentProjectFrames.value
        if (frames.isNotEmpty() && index in frames.indices) {
            _currentPlayFrameIndex.value = index
            _playTimeElapsedMs.value = 0L
            val frame = frames[index]
            if (_isPlayingAnimatic.value) {
                audioSynth.setPreset(frame.audioPreset, frame.audioVolume)
            }
            selectFrame(frame)
        }
    }

    // Simulated high-fidelity full video render and export
    fun startVideoExport(project: Project, frames: List<StoryboardFrame>) {
        if (frames.isEmpty()) return
        _isExporting.value = true
        _exportProgress.value = 0.0f
        _exportLogs.value = emptyList()

        viewModelScope.launch {
            val logs = mutableListOf<String>()
            
            fun addLog(msg: String) {
                logs.add("[GPU RENDER] $msg")
                _exportLogs.value = logs.toList()
                Log.d(TAG, msg)
            }

            addLog("Initializing digital render pipeline for movie: '${project.title}'...")
            delay(800)
            addLog("Validating Aspect Ratio configuration: ${project.aspectRatio} (24 fps target)")
            delay(600)
            addLog("Allocating local offscreen memory framebuffers (Canvas texture layers).")
            delay(500)
            
            val totalFrames = frames.size
            for (i in 0 until totalFrames) {
                val frame = frames[i]
                addLog("Processing Frame ${i + 1}/$totalFrames - Scene Order #${frame.sequenceNumber}")
                delay(300)
                addLog("  ↳ Shot Type: ${frame.shotType} | Camera Movement: ${frame.cameraMovement}")
                delay(200)
                
                // Simulate frame blending / rasterizing based on transitions
                if (frame.drawingData.isNotEmpty()) {
                    val strokeCount = DrawingSerializer.deserializeStrokes(frame.drawingData).size
                    addLog("  ↳ Rasterizing vector sketch canvas ($strokeCount vector stroke pathways).")
                } else {
                    addLog("  ↳ Rasterizing empty vector slate (generating dynamic overlay details).")
                }
                delay(300)

                addLog("  ↳ Embedding audio track layer [Foley Sound Type: ${frame.audioPreset}] at ${frame.audioVolume * 100}% volume scale.")
                delay(200)
                
                if (frame.dialogue.isNotEmpty()) {
                    addLog("  ↳ Blending subtitle overlay: \"${frame.dialogue}\"")
                    delay(200)
                }

                if (i < totalFrames - 1) {
                    addLog("  ↳ Interlacing Scene transition: '${frame.transitionType}' with the subsequent segment.")
                    delay(400)
                } else {
                    addLog("  ↳ Reaching timeline climax point. Seamless fadeout sequence initiated.")
                    delay(300)
                }

                _exportProgress.value = ((i + 1).toFloat() / totalFrames.toFloat()) * 0.9f
            }

            addLog("Multiplexing audio tracks and subtitle elements into a consolidated container file stream...")
            delay(800)
            _exportProgress.value = 0.95f
            
            addLog("Successfully encoded codec components (H.264 video, digital AAC audio envelope).")
            delay(600)
            
            val aspectSlug = project.aspectRatio.replace(":", "_")
            val outputFileName = "${project.title.lowercase().replace(" ", "_")}_$aspectSlug.mp4"
            addLog("Writing finalized media bundle to storage directory: /InternalStorage/CineStoryboardStudio/renders/$outputFileName")
            delay(700)
            
            _exportProgress.value = 1.0f
            addLog("Render finished! ${project.title} exported master successfully to device media hub.")
        }
    }

    fun dismissExport() {
        _isExporting.value = false
        _exportProgress.value = 0.0f
        _exportLogs.value = emptyList()
    }

    override fun onCleared() {
        super.onCleared()
        audioSynth.stop()
    }
}
