package mods.eln.transparentnode.festive

import mods.eln.gl.GL11
import mods.eln.misc.Direction
import mods.eln.misc.Obj3D
import mods.eln.misc.UtilsClient
import mods.eln.node.transparent.*
import java.io.DataInputStream
import java.io.IOException

class StringLightsDescriptor(name: String, val obj: Obj3D?) : TransparentNodeDescriptor(name, FestiveElement::class.java, StringLightsRender::class.java) {
    private val base = obj?.getPart("Lights_Cube.009")
    private val light = obj?.getPart("LightOn_Cube.002")

    override fun hasItemDraw() = true

    override fun drawItem(entity: Boolean) = draw(Direction.ZN, false)

    fun draw(front: Direction, powered: Boolean) {
        val b = base
        val l = light
        if (b != null && l != null) {
            front.glRotateZnRef()
            GL11.glRotatef(180.0f, 0f, 1f, 0f)
            GL11.glTranslatef(-0.5f, -0.5f, -0.5f)
            b.draw()
            if (powered) UtilsClient.drawLight(l)
        }
    }

    override fun mustHaveWall() = true

    override fun mustHaveFloor() = false
}

class StringLightsRender(tileEntity: TransparentNodeEntity, transparentNodeDescriptor: TransparentNodeDescriptor) :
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
        (transparentNodedescriptor as StringLightsDescriptor).draw(front, powered)
    }
}
