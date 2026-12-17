package mods.eln.transparentnode.festive

import mods.eln.gl.GL11
import mods.eln.misc.Direction
import mods.eln.misc.Obj3D
import mods.eln.misc.UtilsClient
import mods.eln.node.transparent.*
import java.io.DataInputStream
import java.io.IOException

class HolidayCandleDescriptor(name: String, val obj: Obj3D?) : TransparentNodeDescriptor(name, FestiveElement::class.java, HolidayCandleRender::class.java) {
    private val base = obj?.getPart("CandleLamp_Cylinder.001")
    private val glass = obj?.getPart("Glass_Cylinder.000")
    private val light = obj?.getPart("LampOn_Cylinder.002")

    override fun hasItemDraw() = true

    override fun drawItem(entity: Boolean) = draw(Direction.ZN, false)

    fun draw(front: Direction, powered: Boolean) {
        val b = base
        val g = glass
        val l = light
        if (b != null && l != null && g != null) {
            front.glRotateZnRef()
            GL11.glTranslatef(-0.5f, -0.5f, 0.5f)
            b.draw()
            UtilsClient.disableCulling()
            if (powered) UtilsClient.drawLight(l)
            GL11.glEnable(GL11.GL_BLEND)
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA)
            g.draw()
            GL11.glDisable(GL11.GL_BLEND)
            UtilsClient.enableCulling()
        }
    }
}

class HolidayCandleRender(tileEntity: TransparentNodeEntity, transparentNodeDescriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(tileEntity, transparentNodeDescriptor) {
    var powered = false

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            powered = stream.readBoolean()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun draw() {
        (transparentNodedescriptor as HolidayCandleDescriptor).draw(front, powered)
    }
}
