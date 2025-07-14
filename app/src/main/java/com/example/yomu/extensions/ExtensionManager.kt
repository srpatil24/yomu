package com.example.yomu.extensions

import android.content.Context
import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.data.entities.Extension
import com.example.yomu.extensions.models.ExtensionConfig
import com.example.yomu.extensions.models.SelectorConfig
import com.example.yomu.extensions.models.SearchSelectors
import com.example.yomu.extensions.models.NovelSelectors
import com.example.yomu.extensions.models.ChapterSelectors
import com.example.yomu.extensions.models.UrlConfig
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException

class ExtensionManager(
    private val context: Context,
    private val extensionDao: ExtensionDao,
    private val httpClient: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    
    private val gson = Gson()
    private val extensionScope = CoroutineScope(ioDispatcher)
    
    private val _extensionSources = MutableStateFlow<Map<String, ExtensionSource>>(emptyMap())
    val extensionSources: StateFlow<Map<String, ExtensionSource>> = _extensionSources
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val extensionsDir: File
        get() = File(context.filesDir, "extensions").apply { mkdirs() }
    
    init {
        loadExtensions()
    }
    
    /**
     * Load all extensions from the extensions directory
     */
    fun loadExtensions() {
        extensionScope.launch {
            _isLoading.value = true
            try {
                // Skip installing built-in example extensions so the app ships with zero bundled sources.

                val sources = mutableMapOf<String, ExtensionSource>()
                
                // Load JSON extensions
                loadJsonExtensions(sources)
                
                // Load Kotlin extensions (if any)
                loadKotlinExtensions(sources)
                
                _extensionSources.value = sources
                
                // Update database with loaded extensions
                updateExtensionDatabase(sources)
                
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Install an extension from a JSON configuration
     */
    suspend fun installExtension(jsonContent: String): Result<ExtensionSource> {
        return withContext(ioDispatcher) {
            try {
                val config = gson.fromJson(jsonContent, ExtensionConfig::class.java)
                
                // Validate extension
                if (config.id.isEmpty() || config.name.isEmpty() || config.baseUrl.isEmpty()) {
                    return@withContext Result.failure(Exception("Invalid extension configuration"))
                }
                
                // Save to extensions directory
                val extensionFile = File(extensionsDir, "${config.id}.json")
                extensionFile.writeText(jsonContent)
                
                // Create extension source
                val source = JsonExtensionSource(config, httpClient, context)
                
                // Update in-memory sources
                val currentSources = _extensionSources.value.toMutableMap()
                currentSources[config.id] = source
                _extensionSources.value = currentSources
                
                // Save to database
                val extension = Extension(
                    id = config.id,
                    name = config.name,
                    version = config.version,
                    lang = config.lang,
                    sourceUrl = config.baseUrl,
                    isActive = true,
                    isSystem = false,
                    filePath = extensionFile.absolutePath
                )
                extensionDao.insertExtension(extension)
                
                Result.success(source)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    /**
     * Uninstall an extension
     */
    suspend fun uninstallExtension(extensionId: String): Result<Unit> {
        return withContext(ioDispatcher) {
            try {
                // Remove from database
                extensionDao.deleteExtensionById(extensionId)
                
                // Remove file
                val extensionFile = File(extensionsDir, "$extensionId.json")
                if (extensionFile.exists()) {
                    extensionFile.delete()
                }
                
                // Remove from in-memory sources
                val currentSources = _extensionSources.value.toMutableMap()
                currentSources.remove(extensionId)
                _extensionSources.value = currentSources
                
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    /**
     * Get extension source by ID
     */
    fun getExtensionSource(extensionId: String): ExtensionSource? {
        return _extensionSources.value[extensionId]
    }
    
    /**
     * Get all extension sources
     */
    fun getAllExtensionSources(): List<ExtensionSource> {
        return _extensionSources.value.values.toList()
    }
    
    /**
     * Get enabled extension sources
     */
    suspend fun getEnabledExtensionSources(): List<ExtensionSource> {
        return withContext(ioDispatcher) {
            // For now, return all sources
            _extensionSources.value.values.toList()
        }
    }
    
    /**
     * Toggle extension enabled/disabled status
     */
    suspend fun toggleExtensionStatus(extensionId: String, enabled: Boolean) {
        withContext(ioDispatcher) {
            extensionDao.updateExtensionStatus(extensionId, enabled)
        }
    }
    
    /**
     * Toggle extension pin status
     */
    suspend fun toggleExtensionPinStatus(extensionId: String, isPinned: Boolean) {
        withContext(ioDispatcher) {
            extensionDao.updateExtensionPinStatus(extensionId, isPinned)
        }
    }
    
    /**
     * Get extension info from database
     */
    fun getExtensionInfo(): Flow<List<Extension>> {
        return extensionDao.getAllExtensions()
    }
    
    private suspend fun loadJsonExtensions(sources: MutableMap<String, ExtensionSource>) {
        try {
            val jsonFiles = extensionsDir.listFiles { file ->
                file.extension == "json"
            } ?: return
            
            for (file in jsonFiles) {
                try {
                    val jsonContent = file.readText()
                    val config = gson.fromJson(jsonContent, ExtensionConfig::class.java)
                    val source = JsonExtensionSource(config, httpClient, context)
                    sources[config.id] = source
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
    
    private suspend fun loadKotlinExtensions(sources: MutableMap<String, ExtensionSource>) {
        // For now, this is a placeholder for Kotlin extensions
        // In the future, this could use reflection or a plugin system
        // to load compiled Kotlin extensions
    }
    
    private suspend fun updateExtensionDatabase(sources: Map<String, ExtensionSource>) {
        try {
            val extensions = sources.values.map { source ->
                Extension(
                    id = source.id,
                    name = source.name,
                    version = source.version,
                    lang = source.lang,
                    sourceUrl = source.baseUrl,
                    isActive = true,
                    isSystem = false,
                    filePath = File(extensionsDir, "${source.id}.json").absolutePath
                )
            }
            extensionDao.insertExtensions(extensions)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Create built-in example extensions
     */
    suspend fun createExampleExtensions() {
        withContext(ioDispatcher) {
            val extensionFile = File(extensionsDir, "royalroad.json")
            if (extensionFile.exists()) return@withContext

            // Create example RoyalRoad extension
            val royalRoadConfig = ExtensionConfig(
                id = "royalroad",
                name = "Royal Road",
                baseUrl = "https://www.royalroad.com",
                lang = "en",
                version = "1.0",
                author = "Yomu",
                description = "Popular English web novel platform",
                selectors = SelectorConfig(
                    search = SearchSelectors(
                        novelList = "div.fiction-list-item",
                        novelTitle = "h2.fiction-title > a",
                        novelAuthor = "span.author > a",
                        novelCover = "img",
                        novelUrl = "h2.fiction-title > a",
                        nextPage = ".pagination .next a"
                    ),
                    novel = NovelSelectors(
                        title = "h1.font-white",
                        author = "h4.font-white a",
                        description = "div.description",
                        cover = "div.row-novel-header img.thumbnail",
                        status = """.fic-header-stats > .label""",
                        genres = ".tags a",
                        chapterList = "table#chapters > tbody > tr",
                        chapterTitle = "a",
                        chapterUrl = "a"
                    ),
                    chapter = ChapterSelectors(
                        content = ".chapter-content"
                    )
                ),
                urls = UrlConfig(
                    search = "/fictions/search?title={query}&page={page}",
                    popular = "/fictions/best-rated?page={page}",
                    latest = "/fictions/latest-updates?page={page}"
                )
            )
            
            // Install RoyalRoad extension
            installExtension(gson.toJson(royalRoadConfig))
        }
    }
} 