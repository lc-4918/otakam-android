package com.otakam.app.account

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException

/** Les images choisies pour un compte ; null garde celle de l'application (l'initiale, le lac). */
data class ProfileImages(val avatar: File? = null, val cover: File? = null)

/** Les deux images du profil. [maxSide] : le plus grand cote garde, en pixels. */
enum class ProfilePicture(val filePrefix: String, val maxSide: Int) {
    AVATAR("avatar", 768),
    COVER("cover", 2048),
}

/**
 * Les images du profil gardees sur le telephone. L'image de fond n'existe que la ; la photo de profil est la copie
 * de celle du compte, que le site montre aussi (cf. AccountSession.syncAvatar). Rangees par compte, elles survivent a
 * une deconnexion et ne passent pas d'un compte a l'autre.
 *
 * Le nom de fichier change a chaque choix : le cache d'images, qui se fie au chemin, ne montre donc jamais
 * l'ancienne.
 */
class ProfileImageStore(private val directory: File, private val clock: () -> Long = System::currentTimeMillis) {

    private val mutableImages = MutableStateFlow(readAll())

    /** Les images de chaque compte, par identifiant de compte. */
    val images: StateFlow<Map<Long, ProfileImages>> = mutableImages.asStateFlow()

    /**
     * Prend le contenu de [source] comme image du compte. L'ancienne n'est effacee qu'une fois la nouvelle en place.
     *
     * @throws IOException si la copie ne s'ecrit pas
     */
    fun replace(accountId: Long, picture: ProfilePicture, source: File) = replace(accountId, picture, source.readBytes())

    @Synchronized
    fun replace(accountId: Long, picture: ProfilePicture, content: ByteArray) {
        directory.mkdirs()
        val previousFiles = filesOf(accountId, picture)
        val stamp = maxOf(clock(), (previousFiles.maxOfOrNull(::stampOf) ?: 0L) + 1)
        val target = File(directory, "${picture.filePrefix}-$accountId-$stamp.jpg")
        val partial = File(directory, "${target.name}.part")
        try {
            partial.writeBytes(content)
            if (!partial.renameTo(target)) throw IOException("cannot rename $partial")
        } finally {
            partial.delete()
        }
        previousFiles.forEach(File::delete)
        mutableImages.value = readAll()
    }

    /** Revient a l'image de l'application. */
    @Synchronized
    fun remove(accountId: Long, picture: ProfilePicture) {
        filesOf(accountId, picture).forEach(File::delete)
        mutableImages.value = readAll()
    }

    /** Le compte est supprime : ses images aussi. */
    fun removeAll(accountId: Long) = ProfilePicture.entries.forEach { remove(accountId, it) }

    private fun filesOf(accountId: Long, picture: ProfilePicture): List<File> =
        directory.listFiles().orEmpty().filter { file ->
            val match = FILE_NAME.matchEntire(file.name) ?: return@filter false
            match.groupValues[1] == picture.filePrefix && match.groupValues[2].toLongOrNull() == accountId
        }

    private fun readAll(): Map<Long, ProfileImages> {
        val accountIds = directory.listFiles().orEmpty()
            .mapNotNull { FILE_NAME.matchEntire(it.name)?.groupValues?.get(2)?.toLongOrNull() }.toSet()
        return accountIds.associateWith { accountId ->
            ProfileImages(
                avatar = filesOf(accountId, ProfilePicture.AVATAR).maxByOrNull(::stampOf),
                cover = filesOf(accountId, ProfilePicture.COVER).maxByOrNull(::stampOf),
            )
        }
    }

    private fun stampOf(file: File): Long = FILE_NAME.matchEntire(file.name)?.groupValues?.get(3)?.toLongOrNull() ?: 0L

    private companion object {
        val FILE_NAME = Regex("(avatar|cover)-(\\d+)-(\\d+)\\.jpg")
    }
}
