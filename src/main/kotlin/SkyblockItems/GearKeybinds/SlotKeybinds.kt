package SkyblockItems.GearKeybinds

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.input.KeyEvent
import net.minecraft.util.StringUtil
import net.minecraft.util.Util
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.item.Items
import net.minecraft.world.item.ItemStack
import org.lwjgl.glfw.GLFW

internal abstract class SlotKeybinds(
    private val Name: String,
    val Title: Regex,
    private val Slots: List<Int>,
    private val DefaultKeys: List<Int>
) {
    private lateinit var Keys: List<KeyMapping>
    private var LastClick = 0L

    abstract fun CanEquip(Stack: ItemStack): Boolean

    fun Register(Category: KeyMapping.Category) {
        Keys = DefaultKeys.mapIndexed { Index, Key ->
            KeyMappingHelper.registerKeyMapping(KeyMapping("key.skyblockitems.$Name.${Index + 1}", Key, Category))
        }
    }

    fun HandleKey(Client: Minecraft, Menu: ChestMenu, Action: Int, Event: KeyEvent): Boolean {
        val Index = Keys.indexOfFirst { it.matches(Event) }
        if (Index < 0) return false
        if (Action != GLFW.GLFW_PRESS) return true

        val Player = Client.player ?: return true
        val GameMode = Client.gameMode ?: return true
        if (Player.containerMenu !== Menu) return true

        val Now = Util.getMillis()
        if (Now - LastClick < ClickCooldownMillis) return true

        val Slot = Slots[Index]
        if (!CanEquip(Menu.getSlot(Slot).item)) return true

        GameMode.handleContainerInput(Menu.containerId, Slot, GLFW.GLFW_MOUSE_BUTTON_LEFT, ContainerInput.PICKUP, Player)
        LastClick = Now
        return true
    }

    companion object {
        private const val ClickCooldownMillis = 200L
        val NumberKeys = (1..9).map { GLFW.GLFW_KEY_0 + it }

        fun IsDyeButton(Stack: ItemStack): Boolean {
            val Item = Stack.item
            return (Item == Items.DYE.gray() || Item == Items.DYE.pink() || Item == Items.DYE.lime()) &&
                !StringUtil.stripColor(Stack.hoverName.string).endsWith(": Empty")
        }
    }
}
