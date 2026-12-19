package SkyblockItems.Repo

import java.nio.charset.StandardCharsets
import java.util.UUID
import com.google.common.collect.HashMultimap
import com.mojang.authlib.GameProfile
import com.mojang.authlib.properties.Property
import com.mojang.authlib.properties.PropertyMap
import net.minecraft.world.item.component.ResolvableProfile
import org.apache.logging.log4j.LogManager

object SkullProfileResolver {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Skulls")

    private val SKULL_ID_PATTERN = Regex("SkullOwner:\\{.*?Id:\"([^\"]+)\"", RegexOption.DOT_MATCHES_ALL)

    private val TEXTURE_VALUE_PATTERN = Regex("Value:\"([^\"]+)\"")

    private val TEXTURE_SIGNATURE_PATTERN = Regex("Signature:\"([^\"]+)\"")

    private val NON_BASE64 = Regex("[^A-Za-z0-9+/=]")

    fun resolveFromRawNbt(skyblockId: String?, rawNbtTag: String?): SkullTextureCache.Entry? {
        if (rawNbtTag == null || "SkullOwner:{" !in rawNbtTag) return null
        return try {
            val rawValue = TEXTURE_VALUE_PATTERN.find(rawNbtTag)?.groupValues?.get(1)
            if (rawValue == null) {
                LOGGER.debug("SkyBlock item {} has a SkullOwner tag but no readable textures Value - leaving its head unskinned.", skyblockId)
                return null
            }
            val value = rawValue.replace(NON_BASE64, "")
            if (value.isBlank()) return null
            val signature = TEXTURE_SIGNATURE_PATTERN.find(rawNbtTag)?.groupValues?.get(1)
                ?.replace(NON_BASE64, "")?.ifBlank { null }
            val uuid = SKULL_ID_PATTERN.find(rawNbtTag)?.groupValues?.get(1)?.let(::parseUuid)
                ?: UUID.nameUUIDFromBytes(value.toByteArray(StandardCharsets.UTF_8))
            SkullTextureCache.Entry(uuid.toString(), value, signature)
        } catch (e: Exception) {
            LOGGER.warn("Failed to extract skull texture for SkyBlock item {} ({}).", skyblockId, e.toString())
            null
        }
    }

    fun buildProfile(entry: SkullTextureCache.Entry): ResolvableProfile {
        val multimap = HashMultimap.create<String, Property>()
        multimap.put("textures", Property("textures", entry.value, entry.signature))
        val id = try {
            UUID.fromString(entry.uuid)
        } catch (badUuid: Exception) {
            UUID.nameUUIDFromBytes(entry.value.toByteArray(StandardCharsets.UTF_8))
        }
        return ResolvableProfile.createResolved(GameProfile(id, "SkyBlockItems", PropertyMap(multimap)))
    }

    private fun parseUuid(raw: String): UUID? {
        val dashed = when {
            '-' in raw -> raw
            raw.length == 32 -> raw.substring(0, 8) + "-" + raw.substring(8, 12) + "-" + raw.substring(12, 16) + "-" + raw.substring(16, 20) + "-" + raw.substring(20)
            else -> return null
        }
        return try {
            UUID.fromString(dashed)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
