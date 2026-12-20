package com.foodnote.app.ui.form

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.R
import com.foodnote.app.data.Food
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.data.ImageStore
import com.foodnote.app.model.Category
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.File

class FoodFormViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    var name by mutableStateOf("")
    var category by mutableStateOf(Category.PLAT)
    var description by mutableStateOf("")
    var imagePath by mutableStateOf<String?>(null)
        private set
    var nameError by mutableStateOf(false)

    var loading by mutableStateOf(true)
        private set
    var saving by mutableStateOf(false)
        private set
    var notFound by mutableStateOf(false)
        private set

    private var original: Food? = null
    private var loadedId: Long? = null
    private var committed = false
    private var cameraFile: File? = null

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages: Flow<Int> = _messages.receiveAsFlow()

    /** Vrai si la saisie diffère de la fiche d'origine (ou n'est pas vide pour une nouvelle fiche). */
    val isDirty: Boolean
        get() {
            val o = original
            return if (o == null) {
                name.isNotBlank() || description.isNotBlank() || imagePath != null
            } else {
                name != o.name || category.name != o.category ||
                    description != o.description || imagePath != o.imagePath
            }
        }

    /** `id` négatif = nouvelle fiche. Sans effet si déjà chargé (rotation d'écran). */
    fun load(id: Long) {
        if (loadedId == id) return
        loadedId = id
        if (id < 0) {
            loading = false
            return
        }
        viewModelScope.launch {
            val food = try {
                repository.get(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (food == null) {
                notFound = true
            } else {
                original = food
                name = food.name
                category = Category.from(food.category)
                description = food.description
                imagePath = food.imagePath
            }
            loading = false
        }
    }

    fun reportError(@StringRes messageRes: Int) {
        viewModelScope.launch { _messages.send(messageRes) }
    }

    // --- Photo ---

    fun onGalleryPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            setNewImage(ImageStore.importFromUri(getApplication(), uri))
        }
    }

    /** Prépare le fichier temporaire de l'appareil photo et retourne son Uri. */
    fun prepareCameraUri(): Uri {
        val context = getApplication<Application>()
        val file = ImageStore.newCameraFile(context)
        cameraFile = file
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun onCameraResult(success: Boolean) {
        val file = cameraFile ?: return
        cameraFile = null
        if (!success) {
            file.delete()
            return
        }
        viewModelScope.launch {
            setNewImage(ImageStore.importFromFile(getApplication(), file))
        }
    }

    fun removeImage() {
        discardPendingImage()
        imagePath = null
    }

    private suspend fun setNewImage(path: String?) {
        if (path == null) {
            _messages.send(R.string.error_image)
            return
        }
        discardPendingImage()
        imagePath = path
    }

    /** Supprime l'image choisie dans ce formulaire si elle n'est pas encore enregistrée. */
    private fun discardPendingImage() {
        if (imagePath != original?.imagePath) ImageStore.delete(imagePath)
    }

    // --- Enregistrement ---

    fun save(onSaved: () -> Unit) {
        if (saving) return
        if (name.isBlank()) {
            nameError = true
            return
        }
        saving = true
        viewModelScope.launch {
            try {
                val o = original
                if (o == null) {
                    repository.add(
                        Food(
                            name = name.trim(),
                            category = category.name,
                            description = description.trim(),
                            imagePath = imagePath,
                        ),
                    )
                } else {
                    repository.update(
                        o.copy(
                            name = name.trim(),
                            category = category.name,
                            description = description.trim(),
                            imagePath = imagePath,
                        ),
                    )
                    if (o.imagePath != null && o.imagePath != imagePath) ImageStore.delete(o.imagePath)
                }
                committed = true
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_save)
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        if (!committed) discardPendingImage()
        cameraFile?.delete()
    }
}
