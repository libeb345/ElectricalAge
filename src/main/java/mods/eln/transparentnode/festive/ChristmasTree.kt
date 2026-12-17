package mods.eln.transparentnode.festive

import mods.eln.ghost.GhostGroup
import mods.eln.gl.GL11
import mods.eln.misc.Direction
import mods.eln.misc.Obj3D
import mods.eln.misc.UtilsClient
import mods.eln.node.transparent.*
import java.io.DataInputStream
import java.io.IOException

class ChristmasTreeDescriptor(name: String, val obj: Obj3D?) : TransparentNodeDescriptor(name, FestiveElement::class.java, ChristmasTreeRender::class.java) {
    private val star = obj?.getPart("StarOn_Star.002")
    private val string1 = obj?.getPart("Strip1_Star.000")
    private val string2 = obj?.getPart("Strip2_Star.001")
    private val tree = obj?.getPart("Tree_Cone.006")

    init {
        val gg = GhostGroup()
        gg.addRectangle(0, 2, 0, 1, -1, 1)
        gg.addElement(1, 2, 0)
        gg.addElement(1, 3, 0)
        gg.removeElement(0, 0, 0)
        ghostGroup = gg
    }

    override fun hasItemDraw() = true

    override fun drawItem(entity: Boolean) = draw(Direction.ZN, 0, false)

    fun draw(front: Direction, delta: Int, powered: Boolean) {
        val s = star
        val t = tree
        val s1 = string1
        val s2 = string2
        if (s != null && t != null && s1 != null && s2 != null) {
            front.glRotateZnRef()
            GL11.glTranslatef(0.5f, -0.5f, 0.5f)
            if (powered) {
                UtilsClient.drawLight(s)
                if (delta > 10) {
                    UtilsClient.drawLight(s2)
                    s1.draw()
                } else {
                    UtilsClient.drawLight(s1)
                    s2.draw()
                }
            } else {
                s.draw()
                s1.draw()
                s2.draw()
            }
            t.draw()
        }
    }
}

class ChristmasTreeRender(tileEntity: TransparentNodeEntity, transparentNodeDescriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(tileEntity, transparentNodeDescriptor) {
    var x = 0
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
        (transparentNodedescriptor as ChristmasTreeDescriptor).draw(front, x, powered)
    }

    override fun refresh(deltaT: Float) {
        x += 1
        if (x > 20) x = 0
    }

    override fun cameraDrawOptimisation(): Boolean = false
}
