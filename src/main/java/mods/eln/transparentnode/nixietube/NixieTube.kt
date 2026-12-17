package mods.eln.transparentnode.nixietube

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
import mods.eln.cable.CableRenderType
import mods.eln.gl.GL11
import mods.eln.i18n.I18N.tr
import mods.eln.misc.*
import mods.eln.node.NodeBase
import mods.eln.node.transparent.*
import mods.eln.registry.ElnDeviceRegistry
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.nbt.NbtElectricalGateInput
import mods.eln.i18n.I18N
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * The Nixie Tube, from the age-series fork (1.7.10, Phase Q): one glowing digit, three signal inputs.
 * Front: dots (0-3 for none/low/high/both), back: digit (0-9), other sides: blank (>= half the signal range).
 * The inputs connect on the bottom pin of their face; it needs no power. Model and digit atlas are age-series assets
 * (CC BY-NC-SA 3.0, Electrical Age team).
 */
class NixieTubeDescriptor(name: String, val obj: Obj3D?) : TransparentNodeDescriptor(name, NixieTubeElement::class.java, NixieTubeRender::class.java) {
    private val display = obj?.getPart("display")
    private val base = obj?.getPart("base")
    private val tube = obj?.getPart("tube")

    init {
        voltageLevelColor = VoltageLevelColor.Neutral
    }

    fun draw(digit: Int, blank: Boolean, dots: Int) {
        val b = base ?: return
        val disp = display ?: return
        val t = tube ?: return
        val d = digit.coerceIn(0, 9)
        val dt = dots.coerceIn(0, 3)
        val o = obj ?: return

        b.draw()
        UtilsClient.enableBlend()
        UtilsClient.disableLight()
        UtilsClient.disableCulling()
        o.bindTexture("digit_atlas.png")
        GL11.glColor4f(1f, 0.4f, 0.2f, 1.0f)
        if (blank) {
            disp.draw(10.0f / 16.0f, 0.0f)
        } else {
            disp.draw(d.toFloat() / 16.0f, 0.0f)
            if (dt != 0) disp.draw((11.0f + dt.toFloat()) / 16.0f, 0.0f)
        }
        UtilsClient.enableLight()
        UtilsClient.enableCulling()

        GL11.glColor4f(1.0f, 1.0f, 1.0f, 0.5f)
        t.draw()
        UtilsClient.disableBlend()
    }

    /** Placed facing the player, its model is turned the other way (as the age-series descriptor did). */
    override fun getFrontFromPlace(side: Direction?, entityLiving: LivingEntity?): Direction? =
        super.getFrontFromPlace(side, entityLiving)?.inverse

    override fun hasItemDraw() = true

    override fun drawItem(entity: Boolean) = draw(0, false, 0)

    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>?, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list?.add(tr("Displays a single glowing digit."))
    }
}

class NixieTubeElement(node: TransparentNode, desc_: TransparentNodeDescriptor) : TransparentNodeElement(node, desc_) {
    val desc = desc_ as NixieTubeDescriptor

    val digitIn = NbtElectricalGateInput("digitIn")
    val blankIn = NbtElectricalGateInput("blankIn")
    val dotsIn = NbtElectricalGateInput("dotsIn")

    var curDigit = 0
    var lastDigit = 0
    var curBlank = false
    var lastBlank = false
    var curDots = 0
    var lastDots = 0

    inner class NixieTubeProcess : IProcess {
        override fun process(time: Double) {
            curDigit = (digitIn.normalized * 10.0).toInt().coerceIn(0, 9)
            curBlank = blankIn.normalized >= 0.5
            curDots = (dotsIn.normalized * 4.0).toInt().coerceIn(0, 3)
            if (curDigit != lastDigit) {
                lastDigit = curDigit
                needPublish()
            }
            if (curBlank != lastBlank) {
                lastBlank = curBlank
                needPublish()
            }
            if (curDots != lastDots) {
                lastDots = curDots
                needPublish()
            }
        }
    }

    val process = NixieTubeProcess()

    override fun initialize() {
        electricalLoadList.add(digitIn)
        electricalLoadList.add(blankIn)
        electricalLoadList.add(dotsIn)
        slowProcessList.add(process)
        connect()
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        if (lrdu != LRDU.Down) return null
        return when (side) {
            front -> dotsIn
            front.inverse -> digitIn
            else -> blankIn
        }
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int {
        if (lrdu != LRDU.Down) return 0
        return NodeBase.maskElectricalInputGate
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node.lrduCubeMask.getTranslate(front.down()).serialize(stream)
            stream.writeByte(curDigit)
            stream.writeBoolean(curBlank)
            stream.writeByte(curDots)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun thermoMeterString(side: Direction) = ""

    override fun multiMeterString(side: Direction): String =
        Utils.plotVolt("N:", digitIn.u) + " " + Utils.plotVolt("B:", blankIn.u) + " " + Utils.plotVolt("D:", dotsIn.u)

    override fun onBlockActivated(entityPlayer: Player?, side: Direction?, vx: Float, vy: Float, vz: Float) = false

    override fun getWaila(): Map<String, String> = mutableMapOf(
        Pair(I18N.tr("Digit"), curDigit.toString()),
        Pair(I18N.tr("Blank"), curBlank.toString()),
        Pair(I18N.tr("Dots"), when (curDots) {
            1 -> "low"
            2 -> "high"
            3 -> "both"
            else -> "none"
        })
    )
}

class NixieTubeRender(entity: TransparentNodeEntity, desc_: TransparentNodeDescriptor) : TransparentNodeElementRender(entity, desc_) {
    val desc = desc_ as NixieTubeDescriptor

    var digit = 0
    var blank = false
    var dots = 0
    val connection = LRDUMask()
    var cableRenderType: CableRenderType? = null

    override fun draw() {
        preserveMatrix {
            front.glRotateXnRef()
            desc.draw(digit, blank, dots)
        }
        cableRenderType = drawCable(front.down(), ElnDeviceRegistry.signalCableDescriptor.render, connection, cableRenderType)
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connection.deserialize(stream)
            digit = stream.readByte().toInt()
            blank = stream.readBoolean()
            dots = stream.readByte().toInt()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        cableRenderType = null
    }

    override fun getCableRender(side: Direction?, lrdu: LRDU?): CableRenderDescriptor? {
        if (side != null && front != null && side == front.down()) return ElnDeviceRegistry.signalCableDescriptor.render
        return null
    }

    override fun notifyNeighborSpawn() {
        super.notifyNeighborSpawn()
        cableRenderType = null
    }
}
