package mods.eln.transparentnode.festive

import mods.eln.i18n.I18N.tr
import mods.eln.misc.Coordonate
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.node.transparent.*
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.lampsupply.LampSupplyElement
import net.minecraft.world.entity.player.Player
import java.io.DataOutputStream
import java.io.IOException

/**
 * Shared element of the age-series festive devices (Phase Q): they draw a small dummy load from the lamp supply
 * channel "xmas" (one of its power channels) and light the room when it carries about 200 V. No cable connection.
 */
class FestiveElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) : TransparentNodeElement(node, descriptor) {

    val electricalLoad = NbtElectricalLoad("electricalLoad")
    val loadResistor = Resistor(electricalLoad, null)
    var powerChannel = "xmas"

    val process = FestiveElementProcess(this)

    init {
        loadResistor.setR(1000.0)
        slowProcessList.add(process)
    }

    override fun thermoMeterString(side: Direction): String = tr("Not as warm as it could be")

    override fun multiMeterString(side: Direction): String = tr("It probably works if you apply ~200v to the xmas wireless channel")

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? = null

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun onBlockActivated(entityPlayer: Player?, side: Direction?, vx: Float, vy: Float, vz: Float): Boolean = false

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int = 0

    override fun initialize() {
        connect()
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            stream.writeBoolean(node.getLightValue() > 4)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    inner class FestiveElementProcess(val elem: FestiveElement) : IProcess {
        var bestChannelHandle: Pair<Double, LampSupplyElement.PowerSupplyChannelHandle>? = null

        private fun findBestSupply(here: Coordonate, forceUpdate: Boolean = false): Pair<Double, LampSupplyElement.PowerSupplyChannelHandle>? {
            val chanMap = LampSupplyElement.channelMap[elem.powerChannel] ?: return null
            val bestChanHand = bestChannelHandle
            if (!(bestChanHand == null || forceUpdate || !chanMap.contains(bestChanHand.second))) {
                return bestChanHand
            }
            val list = LampSupplyElement.channelMap[elem.powerChannel]?.filterNotNull() ?: return null
            val map = list.map { Pair(it.element.sixNode!!.coordonate.trueDistanceTo(here), it) }
            val sortedBy = map.sortedBy { it.first }
            if (sortedBy.isEmpty()) return null
            val chanHand = sortedBy.first()
            bestChannelHandle = chanHand
            return bestChannelHandle
        }

        override fun process(time: Double) {
            val lampSupplyList = findBestSupply(elem.node.coordonate)
            val best = lampSupplyList?.second
            if (best != null && best.element.getChannelState(best.id)) {
                best.element.addToRp(elem.loadResistor.getR())
                elem.electricalLoad.setU(best.element.powerLoad.getU())
            } else {
                elem.electricalLoad.setU(0.0)
            }
            var lightDouble = 12 * (Math.abs(elem.loadResistor.getU()) - 180.0) / 20.0
            lightDouble *= 16
            elem.node.setLightValue(lightDouble.toInt().coerceIn(0, 15))
        }
    }
}
