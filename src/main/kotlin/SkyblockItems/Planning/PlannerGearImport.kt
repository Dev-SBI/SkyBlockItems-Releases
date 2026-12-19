package SkyblockItems.Planning

import SkyblockItems.isOnHypixel
import SkyblockItems.Repo.SkyblockItemRealNbt
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.multiplayer.ClientPacketListener
import net.minecraft.client.player.LocalPlayer
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

object PlannerGearImport {
    private var receiver: ((Map<MiningGearSlot, ItemStack>) -> Unit)? = null
    private var connection: ClientPacketListener? = null
    private var ticks = 0
    private var stable = 0
    private var signature = ""
    private var menu: AbstractContainerMenu? = null
    private var captured = emptyMap<MiningGearSlot, ItemStack>()
    private val statsSlots = mapOf(
        MiningGearSlot.HELMET to 11, MiningGearSlot.CHESTPLATE to 20,
        MiningGearSlot.LEGGINGS to 29, MiningGearSlot.BOOTS to 38, MiningGearSlot.NECKLACE to 10,
        MiningGearSlot.CLOAK to 19, MiningGearSlot.BELT to 28, MiningGearSlot.GLOVES to 37, MiningGearSlot.TOOL to 2
    )

    fun snapshot(client: Minecraft): Map<MiningGearSlot, ItemStack> =
        if (connection === client.connection) captured.mapValues { it.value.copy() } else emptyMap()

    fun begin(client: Minecraft, receive: (Map<MiningGearSlot, ItemStack>) -> Unit) {
        if (connection !== client.connection) clear()
        receiver = receive
        connection = client.connection
        ticks = 0
        resetMenu(null)
        client.gui.setScreen(null)
        client.player?.sendSystemMessage(Component.literal("[SBI] Run /stats to import your armor and equipment. The planner will reopen after reading Stats & Equipment."))
    }

    fun clear() {
        receiver = null
        connection = null
        ticks = 0
        resetMenu(null)
        captured = emptyMap()
    }

    private fun resetMenu(next: AbstractContainerMenu?) {
        stable = 0
        signature = ""
        menu = next
    }

    fun tick(client: Minecraft) {
        if (client.connection !== connection) {
            clear()
            connection = client.connection
        }
        if (receiver != null && ++ticks > 1200) {
            receiver = null
            client.player?.sendSystemMessage(Component.literal("[SBI] Gear import timed out. Open the planner and select Read /stats to try again."))
        }
        val screen = client.gui.screen() as? AbstractContainerScreen<*>
        if (screen == null) {
            resetMenu(null)
            return
        }
        val player = client.player ?: return
        if (player.tickCount % 5 != 0 || !client.isOnHypixel) return

        val title = ChatFormatting.stripFormatting(screen.title.string)?.trim()?.lowercase() ?: return
        if ("profile" !in title && "stats" !in title && "equipment" !in title) return
        val selfStats = title == "stats & equipment" || title == "stats and equipment"
        val slots = screen.menu.slots.filter { it.container !== player.inventory }
        if (!selfStats && !isOwnProfile(title, player, slots)) return
        val data = PlanningCatalog.current() ?: return
        if (menu !== screen.menu) resetMenu(screen.menu)

        val gear = readGear(player, data, slots, selfStats)
        if (gear.isEmpty()) return
        val next = gear.entries.joinToString { (slot, stack) -> "${slot.name}${MiningItemPlan.attributes(stack)}" }
        stable = if (next == signature) stable + 1 else 0
        signature = next
        captured = gear

        val complete = receiver ?: return
        if (stable < 4) return
        receiver = null
        ticks = 0
        player.closeContainer()
        complete(snapshot(client))
    }

    private fun isOwnProfile(title: String, player: LocalPlayer, slots: List<Slot>): Boolean {
        if (title.startsWith("your ")) return true
        val playerName = Regex.escape(player.name.string.lowercase())
        if (Regex("(?<![a-z0-9_])$playerName(?![a-z0-9_])").containsMatchIn(title)) return true
        return title.contains("profile") && slots.any {
            it.item.get(DataComponents.PROFILE)?.partialProfile()?.id() == player.uuid
        }
    }

    private fun readGear(
        player: LocalPlayer,
        data: PlanningCatalog.Snapshot,
        slots: List<Slot>,
        selfStats: Boolean
    ): Map<MiningGearSlot, ItemStack> = buildMap {
        for (position in MiningGearSlot.entries) {
            val equipmentSlot = position.equipmentSlot ?: continue
            if (position == MiningGearSlot.TOOL) continue
            val stack = player.getItemBySlot(equipmentSlot)
            val id = SkyblockItemRealNbt.getId(stack) ?: continue
            if (data.item(id)?.category in position.categories) put(position, stack.copy())
        }
        if (selfStats) {
            for ((position, index) in statsSlots) {
                val stack = slots.firstOrNull { it.containerSlot == index }?.item ?: continue
                val id = SkyblockItemRealNbt.getId(stack) ?: continue
                val category = data.item(id)?.category
                if (category.isNullOrEmpty() || category in position.categories) put(position, stack.copy())
            }
        }
        for (slot in slots) {
            val stack = slot.item
            val id = SkyblockItemRealNbt.getId(stack) ?: continue
            val category = data.item(id)?.category ?: continue
            val position = MiningGearSlot.entries.firstOrNull {
                category in it.categories && (selfStats || it != MiningGearSlot.TOOL)
            } ?: continue
            if (!selfStats || position !in this) put(position, stack.copy())
        }
    }
}
