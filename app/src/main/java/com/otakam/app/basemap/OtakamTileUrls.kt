package com.otakam.app.basemap

/**
 * Les adresses du fond Otakam tuile par tuile (TL-16).
 *
 * Le style publie designe ses archives en `pmtiles://https://<hote>/fond/tiles/<archive>.pmtiles` : MapLibre lit
 * alors des plages d'octets d'un fichier de plusieurs dizaines de Go, et une tuile n'a pas d'adresse a elle. Le
 * serveur sert aussi chaque tuile a part (`/fond/xyz/<archive>/{z}/{x}/{y}.<ext>`, module pmtiles_proxy de
 * Caddy) : c'est ainsi que l'application lit le fond, pour que ses zones hors ligne repondent a la place du
 * reseau, tuile par tuile, sans changer de style.
 */
object OtakamTileUrls {
    private val archiveUrl = Regex("""^pmtiles://(https?://[^/]+)/fond/tiles/([A-Za-z0-9._-]+)\.pmtiles$""")
    private val tileUrl = Regex("""^(https?://[^/]+)/fond/xyz/([A-Za-z0-9._-]+)/(\d{1,2})/(\d+)/(\d+)\.([a-z]+)$""")
    private val tileJsonUrl = Regex("""^(https?://[^/]+)/fond/xyz/([A-Za-z0-9._-]+)\.json$""")

    /** Une archive du fond : son serveur et son nom (sans `.pmtiles`). */
    data class Archive(val server: String, val name: String) {
        /** Le TileJSON de l'archive : ses niveaux, son emprise et le modele de ses tuiles. */
        val tileJson: String get() = "$server/fond/xyz/$name.json"

        fun tiles(extension: String): String = "$server/fond/xyz/$name/{z}/{x}/{y}.$extension"
    }

    /** Une tuile demandee par la carte. */
    data class Tile(val archive: String, val z: Int, val x: Int, val y: Int, val extension: String)

    /** L'archive d'une source `pmtiles://` du fond Otakam ; null pour toute autre adresse. */
    fun archiveOf(sourceUrl: String?): Archive? =
        sourceUrl?.let { archiveUrl.matchEntire(it) }?.let { Archive(it.groupValues[1], it.groupValues[2]) }

    /** La tuile d'une adresse `/fond/xyz/...` ; null pour toute autre adresse. */
    fun tileOf(url: String): Tile? {
        val match = tileUrl.matchEntire(url.substringBefore('?')) ?: return null
        val (_, archive, z, x, y, extension) = match.destructured
        return Tile(archive, z.toInt(), x.toIntOrNull() ?: return null, y.toIntOrNull() ?: return null, extension)
    }

    /** Le nom de l'archive d'une adresse de TileJSON `/fond/xyz/<archive>.json` ; null sinon. */
    fun tileJsonArchiveOf(url: String): String? = tileJsonUrl.matchEntire(url.substringBefore('?'))?.groupValues?.get(2)

    /**
     * L'extension des tuiles d'un relief : les reliefs "terrarium" sont des PNG (celui du fond l'est). Une
     * image recomprimee perdrait les altitudes, aucun relief n'est donc en JPEG ou en WebP avec perte.
     */
    const val DEM_EXTENSION = "png"
}
