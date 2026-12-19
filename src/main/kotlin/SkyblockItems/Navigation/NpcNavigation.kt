package SkyblockItems.Navigation

import kotlin.math.abs
import SkyblockItems.isOnHypixel
import SkyblockItems.Repo.NpcShopIndex
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.gizmos.GizmoStyle
import net.minecraft.gizmos.Gizmos
import net.minecraft.gizmos.TextGizmo
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

object NpcNavigation {
    private const val COLOR = 0xFF55FFFF.toInt()
    private var destination: NpcShopIndex.Seller? = null
    private var level: ClientLevel? = null
    private var worldTicks = 0
    private var npc: Entity? = null
    private var searchTicks = 0
    private var names = emptySet<String>()

    fun canNavigate(seller: NpcShopIndex.Seller?) =
        seller?.position != null && !seller.islandId.isNullOrBlank() && !seller.island.isNullOrBlank()

    fun navigate(seller: NpcShopIndex.Seller) {
        if (!canNavigate(seller)) return
        destination = seller
        names = (seller.aliases + seller.name).mapTo(mutableSetOf(), ::normalizeName)
        resetSearch()
        val player = Minecraft.getInstance().player ?: return
        player.sendOverlayMessage(Component.literal("Waypoint set: ${seller.name} (${seller.island})").withStyle(ChatFormatting.AQUA))
        player.closeContainer()
    }

    fun clear() {
        destination = null
        level = null
        worldTicks = 0
        names = emptySet()
        resetSearch()
    }

    private fun resetSearch() {
        npc = null
        searchTicks = 0
    }

    fun tick(client: Minecraft) {
        if (client.level !== level) {
            level = client.level
            worldTicks = 0
            resetSearch()
        }
        if (worldTicks < 20) worldTicks++
        val seller = destination ?: return
        val player = client.player ?: return
        val world = level ?: return
        if (worldTicks < 20 || !client.isOnHypixel) return

        val area = client.connection?.onlinePlayers?.asSequence()
            ?.mapNotNull { it.tabListDisplayName?.string?.let(ChatFormatting::stripFormatting)?.trim() }
            ?.firstOrNull { it.startsWith("Area: ") }
            ?.substringAfter("Area: ") ?: return
        val areaKey = normalize(area)
        if (areaKey != normalize(seller.island.orEmpty()) && areaKey != normalize(seller.islandId.orEmpty())) return

        val playerPosition = player.position()
        val position = seller.positions.minByOrNull(playerPosition::distanceToSqr) ?: seller.position ?: return
        if (npc?.isRemoved == true) npc = null
        if (npc == null && searchTicks-- <= 0) {
            searchTicks = 10
            npc = findNpc(world, player, position)
        }
        val npcPosition = npc?.position()
        val block = supportingBlock(world, npcPosition ?: position)
        val target = if (npcPosition != null) Vec3(block.x + 0.5, block.y + 1.0, block.z + 0.5) else position
        val difference = playerPosition.subtract(target)
        if (abs(difference.x) <= 2 && abs(difference.y) <= 2 && abs(difference.z) <= 2) {
            destination = null
            npc = null
            return
        }
        renderWaypoint(client, seller.name, block, playerPosition.distanceTo(target))
    }

    private fun findNpc(world: ClientLevel, player: Entity, position: Vec3): Entity? {
        val x = position.x
        val y = position.y
        val z = position.z
        val bounds = AABB(x - 8, y - 5, z - 8, x + 8, y + 5, z + 8)
        return world.getEntitiesOfClass(Entity::class.java, bounds) { entity ->
            entity !== player && !entity.isRemoved &&
                (normalizeName(entity.name.string) in names || entity.customName?.string?.let(::normalizeName) in names)
        }.minByOrNull { entity ->
            entity.position().distanceToSqr(position) + if (entity is ArmorStand) 1000.0 else 0.0
        }
    }

    private fun renderWaypoint(client: Minecraft, name: String, block: BlockPos, distance: Double) {
        client.collectPerTickGizmos().use {
            Gizmos.cuboid(block, GizmoStyle.strokeAndFill(COLOR, 2f, 0x3055FFFF)).setAlwaysOnTop()
            Gizmos.billboardText(
                "$name (${Math.round(distance)} m)",
                Vec3(block.x + 0.5, block.y + 2.5, block.z + 0.5),
                TextGizmo.Style.forColorAndCentered(COLOR).withScale(maxOf(0.025, distance * 0.0025).toFloat())
            ).setAlwaysOnTop()
        }
    }

    private fun supportingBlock(world: ClientLevel, position: Vec3): BlockPos {
        val block = BlockPos.containing(position.x, position.y - 0.01, position.z)
        for (offset in 0..5) {
            val candidate = block.below(offset)
            if (!world.isLoaded(candidate)) break
            if (!world.getBlockState(candidate).getCollisionShape(world, candidate).isEmpty) return candidate
        }
        return block
    }

    private fun normalizeName(name: String) =
        normalize(ChatFormatting.stripFormatting(name)?.removePrefix("[NPC] ") ?: name)

    private fun normalize(name: String) = name.trim().lowercase().removePrefix("the ")
}
