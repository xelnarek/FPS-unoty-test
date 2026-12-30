package com.example.ember.gfx

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshBuffer(vertices: FloatArray, indices: IntArray) {
    val vao: Int
    val vbo: Int
    val ebo: Int
    val indexCount = indices.size

    init {
        val vaoArr = IntArray(1)
        val bufArr = IntArray(2)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(2, bufArr, 0)
        vao = vaoArr[0]
        vbo = bufArr[0]
        ebo = bufArr[1]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
        val iBuf: IntBuffer = ByteBuffer.allocateDirect(indices.size * 4)
            .order(ByteOrder.nativeOrder()).asIntBuffer().apply { put(indices); position(0) }

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 4, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4 // pos(3) + normal(3) + uv(2)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
    }

    fun release() {
        GLES30.glDeleteBuffers(2, intArrayOf(vbo, ebo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}

class MeshLibrary {
    val arenaFloor = ProceduralMeshes.arenaDisc(radius = 25.4f, segments = 64)
    val column = ProceduralMeshes.brutalistColumn(height = 18f, baseR = 1.45f, sides = 8)
    val obelisk = ProceduralMeshes.obelisk(height = 38f, width = 3.2f)
    val cathedralArch = ProceduralMeshes.cathedralArch(span = 46f, height = 22f, thickness = 1.15f)
    val banner = ProceduralMeshes.banner(width = 1.9f, height = 7.2f, segY = 12)
    val bell = ProceduralMeshes.cathedralBell(height = 4.2f, radius = 2.15f)
    val squid = ProceduralMeshes.enemySquid()
    val spider = ProceduralMeshes.enemySpider()
    val oracle = ProceduralMeshes.enemyOracle()
    val cultist = ProceduralMeshes.enemyCultist()
    val wraith = ProceduralMeshes.enemyWraith()
    val juggernaut = ProceduralMeshes.enemyJuggernaut()
    val leech = ProceduralMeshes.enemyLeech()
    val seraph = ProceduralMeshes.enemySeraph()
    val sentinel = ProceduralMeshes.enemySentinel()
    val herald = ProceduralMeshes.miniBossHerald()
    val matriarch = ProceduralMeshes.miniBossMatriarch()
    val inquisitor = ProceduralMeshes.miniBossInquisitor()
    val sapper = ProceduralMeshes.enemySapper()
    val mortar = ProceduralMeshes.enemyMortar()
    val riftweaver = ProceduralMeshes.enemyRiftweaver()
    val harpooner = ProceduralMeshes.enemyHarpooner()
    val gatekeeper = ProceduralMeshes.enemyGatekeeper()
    val archon = ProceduralMeshes.enemyArchon()
    val distantSpire = ProceduralMeshes.distantSpire()
    val brazier = ProceduralMeshes.brazier()
    val brazierFlame = ProceduralMeshes.brazierFlame()
    val pylon = ProceduralMeshes.arcanePylon()
    val shrine = ProceduralMeshes.roguelikeShrine()
    val weapon = ProceduralMeshes.fppWeapon()
    val weaponLancer = ProceduralMeshes.fppWeaponLancer()
    val weaponReaper = ProceduralMeshes.fppWeaponReaper()
    val weaponCantor = ProceduralMeshes.fppWeaponCantor()
    val weaponSunburst = ProceduralMeshes.fppWeaponSunburst()
    val weaponMortar = ProceduralMeshes.fppWeaponMortar()
    val weaponBastion = ProceduralMeshes.fppWeaponBastion()
    val weaponCoreRing = ProceduralMeshes.fppWeaponCoreRing()
    val muzzleFlare = ProceduralMeshes.fppMuzzleFlare()
    val gem = ProceduralMeshes.octahedron(0.32f, 0.56f)
    val sphere = ProceduralMeshes.sphere(1.0f, 12, 16)
    val lightShaft = ProceduralMeshes.coneOpen(topR = 1.1f, botR = 6.2f, height = 24f, seg = 18)
    val pedestal = ProceduralMeshes.pedestal()
    val fullscreenQuad = ProceduralMeshes.fullscreenQuad()

    fun release() {
        listOf(
            arenaFloor, column, obelisk, cathedralArch, banner, bell,
            squid, spider, oracle, cultist, wraith, juggernaut,
            leech, seraph, sentinel, herald, matriarch, inquisitor,
            sapper, mortar, riftweaver, harpooner, gatekeeper, archon,
            distantSpire, brazier, brazierFlame, pylon, shrine,
            weapon, weaponLancer, weaponReaper, weaponCantor,
            weaponSunburst, weaponMortar, weaponBastion, weaponCoreRing, muzzleFlare,
            gem, sphere, lightShaft, pedestal, fullscreenQuad
        ).forEach { it.release() }
    }
}

private class MeshBuilder {
    private val verts = ArrayList<Float>(1024)
    private val inds = ArrayList<Int>(1536)

    fun vert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float): Int {
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        val idx = verts.size / 8
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx / len); verts.add(ny / len); verts.add(nz / len)
        verts.add(u); verts.add(v)
        return idx
    }

    fun tri(a: Int, b: Int, c: Int) {
        inds.add(a); inds.add(b); inds.add(c)
    }

    fun quad(a: Int, b: Int, c: Int, d: Int) {
        tri(a, b, c); tri(a, c, d)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val faces = arrayOf(
            floatArrayOf(0f, 0f, 1f, -hx, -hy, hz, hx, -hy, hz, hx, hy, hz, -hx, hy, hz),
            floatArrayOf(0f, 0f, -1f, hx, -hy, -hz, -hx, -hy, -hz, -hx, hy, -hz, hx, hy, -hz),
            floatArrayOf(1f, 0f, 0f, hx, -hy, hz, hx, -hy, -hz, hx, hy, -hz, hx, hy, hz),
            floatArrayOf(-1f, 0f, 0f, -hx, -hy, -hz, -hx, -hy, hz, -hx, hy, hz, -hx, hy, -hz),
            floatArrayOf(0f, 1f, 0f, -hx, hy, hz, hx, hy, hz, hx, hy, -hz, -hx, hy, -hz),
            floatArrayOf(0f, -1f, 0f, -hx, -hy, -hz, hx, -hy, -hz, hx, -hy, hz, -hx, -hy, hz)
        )
        for (f in faces) {
            val a = vert(cx + f[3], cy + f[4], cz + f[5], f[0], f[1], f[2], 0f, 0f)
            val b = vert(cx + f[6], cy + f[7], cz + f[8], f[0], f[1], f[2], 1f, 0f)
            val c = vert(cx + f[9], cy + f[10], cz + f[11], f[0], f[1], f[2], 1f, 1f)
            val d = vert(cx + f[12], cy + f[13], cz + f[14], f[0], f[1], f[2], 0f, 1f)
            quad(a, b, c, d)
        }
    }

    fun addLathe(
        radii: FloatArray,
        heights: FloatArray,
        sides: Int,
        cx: Float = 0f,
        cy: Float = 0f,
        cz: Float = 0f
    ) {
        val rings = radii.size
        val base = ArrayList<Int>(rings * (sides + 1))
        for (r in 0 until rings) {
            val rad = radii[r]
            val y = cy + heights[r]
            val v = r.toFloat() / (rings - 1).coerceAtLeast(1)
            val prevR = if (r > 0) radii[r - 1] else rad
            val nextR = if (r < rings - 1) radii[r + 1] else rad
            val prevH = if (r > 0) heights[r - 1] else heights[r] - 0.1f
            val nextH = if (r < rings - 1) heights[r + 1] else heights[r] + 0.1f
            val dr = nextR - prevR
            val dh = nextH - prevH
            for (s in 0..sides) {
                val a = (s.toFloat() / sides) * (PI * 2.0).toFloat()
                val ca = cos(a); val sa = sin(a)
                val nx = ca * dh
                val ny = -dr
                val nz = sa * dh
                base.add(vert(cx + ca * rad, y, cz + sa * rad, nx, ny, nz, s.toFloat() / sides, v))
            }
        }
        val row = sides + 1
        for (r in 0 until rings - 1) {
            for (s in 0 until sides) {
                val a = base[r * row + s]
                val b = base[r * row + s + 1]
                val c = base[(r + 1) * row + s + 1]
                val d = base[(r + 1) * row + s]
                quad(a, d, c, b)
            }
        }
    }

    fun addTaperedSpike(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r0: Float, r1: Float, sides: Int = 5
    ) {
        val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
        val ux = dx / len; val uy = dy / len; val uz = dz / len
        val refX = if (kotlin.math.abs(uy) < 0.9f) 0f else 1f
        val refY = if (kotlin.math.abs(uy) < 0.9f) 1f else 0f
        val refZ = 0f
        var tx = uy * refZ - uz * refY
        var ty = uz * refX - ux * refZ
        var tz = ux * refY - uy * refX
        val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.001f)
        tx /= tLen; ty /= tLen; tz /= tLen
        val bx = uy * tz - uz * ty
        val by = uz * tx - ux * tz
        val bz = ux * ty - uy * tx

        val ring0 = IntArray(sides + 1)
        val ring1 = IntArray(sides + 1)
        for (s in 0..sides) {
            val a = (s.toFloat() / sides) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            val nx = tx * ca + bx * sa
            val ny = ty * ca + by * sa
            val nz = tz * ca + bz * sa
            ring0[s] = vert(x0 + nx * r0, y0 + ny * r0, z0 + nz * r0, nx, ny, nz, s.toFloat() / sides, 0f)
            ring1[s] = vert(x1 + nx * r1, y1 + ny * r1, z1 + nz * r1, nx, ny, nz, s.toFloat() / sides, 1f)
        }
        for (s in 0 until sides) {
            quad(ring0[s], ring0[s + 1], ring1[s + 1], ring1[s])
        }
    }

    fun build(): MeshBuffer = MeshBuffer(verts.toFloatArray(), inds.toIntArray())
}

object ProceduralMeshes {

    fun arenaDisc(radius: Float, segments: Int): MeshBuffer {
        val mb = MeshBuilder()
        val center = mb.vert(0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f)
        val ring = IntArray(segments + 1)
        val outer = IntArray(segments + 1)
        val skirt = IntArray(segments + 1)
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            val px = ca * radius
            val pz = sa * radius
            ring[i] = mb.vert(px, 0f, pz, 0f, 1f, 0f, px * 0.18f, pz * 0.18f)
            outer[i] = mb.vert(px, 0f, pz, ca, 0.25f, sa, i.toFloat() / segments * 8f, 0f)
            skirt[i] = mb.vert(px * 0.94f, -3.5f, pz * 0.94f, ca, -0.35f, sa, i.toFloat() / segments * 8f, 1f)
        }
        for (i in 0 until segments) {
            mb.tri(center, ring[i + 1], ring[i])
            mb.quad(outer[i], outer[i + 1], skirt[i + 1], skirt[i])
        }
        return mb.build()
    }

    fun brutalistColumn(height: Float, baseR: Float, sides: Int): MeshBuffer {
        val mb = MeshBuilder()
        val radii = floatArrayOf(baseR * 1.38f, baseR * 1.35f, baseR * 0.92f, baseR * 0.85f, baseR * 1.25f, baseR * 1.3f, 0.05f)
        val heights = floatArrayOf(0f, 1.4f, 2.2f, height - 2.6f, height - 1.5f, height, height)
        mb.addLathe(radii, heights, sides)
        return mb.build()
    }

    fun obelisk(height: Float, width: Float): MeshBuffer {
        val mb = MeshBuilder()
        // Stepped brutalist monolith plinth + tapered fluted shaft + sharp crown
        mb.addLathe(
            floatArrayOf(width * 1.65f, width * 1.55f, width * 1.22f, width * 0.94f, width * 0.72f, width * 0.88f, width * 0.58f, 0.06f),
            floatArrayOf(-12f, -2f, 1.5f, 4f, height - 10f, height - 8.2f, height - 7.5f, height),
            4
        )
        // Four soaring gothic buttress ribs around the shaft
        for (i in 0 until 4) {
            val a = (i * 0.5f + 0.25f) * PI.toFloat()
            val ca = cos(a); val sa = sin(a)
            mb.addTaperedSpike(ca * width * 1.38f, -4f, sa * width * 1.38f, ca * width * 0.84f, height * 0.58f, sa * width * 0.84f, 0.42f, 0.14f, 4)
            mb.addTaperedSpike(ca * width * 1.05f, height * 0.62f, sa * width * 1.05f, ca * width * 1.22f, height * 0.84f, sa * width * 1.22f, 0.26f, 0.04f, 4)
        }
        return mb.build()
    }

    fun cathedralArch(span: Float, height: Float, thickness: Float): MeshBuffer {
        val mb = MeshBuilder()
        val segs = 14
        var px = -span * 0.5f
        var py = 0f
        for (i in 1..segs) {
            val t = i.toFloat() / segs
            val x = -span * 0.5f + span * t
            val y = height * sin(t * PI.toFloat()).let { s -> s * 0.88f + s * s * 0.12f }
            mb.addTaperedSpike(px, py, 0f, x, y, 0f, thickness, thickness, 6)
            px = x; py = y
        }
        return mb.build()
    }

    fun banner(width: Float, height: Float, segY: Int): MeshBuffer {
        val mb = MeshBuilder()
        val hw = width * 0.5f
        val rows = ArrayList<Int>((segY + 1) * 2)
        for (r in 0..segY) {
            val v = r.toFloat() / segY
            val taper = if (r == segY) 0.1f else (1f - v * 0.22f)
            val y = -v * height
            rows.add(mb.vert(-hw * taper, y, 0f, 0f, 0f, 1f, 0f, v))
            rows.add(mb.vert(hw * taper, y, 0f, 0f, 0f, 1f, 1f, v))
        }
        for (r in 0 until segY) {
            val a = rows[r * 2]
            val b = rows[r * 2 + 1]
            val c = rows[(r + 1) * 2 + 1]
            val d = rows[(r + 1) * 2]
            mb.quad(a, d, c, b)
            mb.quad(a, b, c, d) // double sided
        }
        return mb.build()
    }

    fun cathedralBell(height: Float, radius: Float): MeshBuffer {
        val mb = MeshBuilder()
        mb.addLathe(
            floatArrayOf(0.08f, radius * 0.34f, radius * 0.52f, radius * 0.66f, radius * 0.92f, radius * 1.15f, radius * 1.0f),
            floatArrayOf(height, height * 0.9f, height * 0.68f, height * 0.42f, height * 0.16f, 0f, -0.15f),
            16
        )
        return mb.build()
    }

    fun enemySquid(): MeshBuffer {
        val mb = MeshBuilder()
        // Sculpted armored mantle head
        mb.addLathe(
            floatArrayOf(0.04f, 0.46f, 0.86f, 0.78f, 0.45f, 0.52f, 0.18f),
            floatArrayOf(1.55f, 1.25f, 0.75f, 0.3f, 0.05f, -0.18f, -0.3f),
            10
        )
        // Dorsal crest horns
        mb.addTaperedSpike(0f, 0.9f, -0.1f, 0f, 1.85f, -0.75f, 0.18f, 0.02f, 4)
        // 6 swept menacing tentacles
        for (i in 0 until 6) {
            val a = (i.toFloat() / 6f) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            val mx = ca * 0.72f; val mz = sa * 0.72f
            mb.addTaperedSpike(ca * 0.38f, 0.05f, sa * 0.38f, mx, -0.65f, mz, 0.14f, 0.09f, 5)
            mb.addTaperedSpike(mx, -0.65f, mz, ca * 0.46f, -1.45f, sa * 0.46f, 0.09f, 0.02f, 5)
        }
        return mb.build()
    }

    fun enemySpider(): MeshBuffer {
        val mb = MeshBuilder()
        // Brutalist carapace body
        mb.addBox(0f, 0.25f, 0f, 1.05f, 0.55f, 1.35f)
        mb.addTaperedSpike(0f, 0.5f, 0.2f, 0f, 1.05f, -0.35f, 0.34f, 0.04f, 4)
        mb.addTaperedSpike(0f, 0.25f, 0.55f, 0f, 0.18f, 1.15f, 0.22f, 0.03f, 4)
        // 6 angular jointed legs
        for (side in -1..1 step 2) {
            for (k in -1..1) {
                val zOff = k * 0.44f
                val kneeX = side * 1.12f
                val kneeY = 0.72f
                val kneeZ = zOff * 1.2f
                val footX = side * 1.55f
                val footZ = zOff * 1.55f
                mb.addTaperedSpike(side * 0.45f, 0.25f, zOff, kneeX, kneeY, kneeZ, 0.12f, 0.08f, 4)
                mb.addTaperedSpike(kneeX, kneeY, kneeZ, footX, -0.75f, footZ, 0.08f, 0.025f, 4)
            }
        }
        return mb.build()
    }

    fun enemyOracle(): MeshBuffer {
        val mb = MeshBuilder()
        // Split floating obsidian diamond spires flanking central eye core
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.85f, -0.1f, 0f, side * 1.15f, 1.45f, 0f, 0.36f, 0.04f, 4)
            mb.addTaperedSpike(side * 0.85f, -0.1f, 0f, side * 1.1f, -1.45f, 0f, 0.34f, 0.04f, 4)
        }
        // Central crowned eye diamond
        mb.addLathe(
            floatArrayOf(0.05f, 0.62f, 0.86f, 0.62f, 0.05f),
            floatArrayOf(1.1f, 0.45f, 0f, -0.45f, -1.1f),
            8
        )
        // Halo ring
        val segs = 16
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI * 2.0).toFloat()
            val a1 = ((i + 1).toFloat() / segs) * (PI * 2.0).toFloat()
            mb.addTaperedSpike(
                cos(a0) * 1.5f, sin(a0) * 1.5f, 0f,
                cos(a1) * 1.5f, sin(a1) * 1.5f, 0f,
                0.08f, 0.08f, 4
            )
        }
        return mb.build()
    }

    fun fppWeapon(): MeshBuffer {
        val mb = MeshBuilder()
        // Sculpted gothic relic rifle: stepped obsidian receiver, brass ribs, dual bayonets & rune chamber
        mb.addBox(0f, 0f, 0.04f, 0.17f, 0.18f, 0.64f)
        mb.addBox(0f, 0.115f, -0.08f, 0.105f, 0.055f, 0.72f)
        mb.addBox(0f, 0.015f, -0.48f, 0.092f, 0.105f, 0.48f)
        // Stepped barrel shroud ribs & heat vents
        for (k in 0 until 4) {
            val zOff = -0.20f - k * 0.12f
            mb.addBox(0f, 0.025f, zOff, 0.145f, 0.135f, 0.045f)
        }
        // Flanked obsidian armor rails & muzzle crown
        mb.addBox(-0.105f, 0.015f, -0.10f, 0.042f, 0.125f, 0.54f)
        mb.addBox(0.105f, 0.015f, -0.10f, 0.042f, 0.125f, 0.54f)
        mb.addBox(0f, 0.025f, -0.69f, 0.165f, 0.145f, 0.07f)
        // Twin swept bayonet blades & under-barrel relic rod
        mb.addTaperedSpike(-0.105f, 0.015f, -0.18f, -0.135f, -0.02f, -0.92f, 0.042f, 0.01f, 4)
        mb.addTaperedSpike(0.105f, 0.015f, -0.18f, 0.135f, -0.02f, -0.92f, 0.042f, 0.01f, 4)
        mb.addTaperedSpike(0f, -0.075f, -0.12f, 0f, -0.055f, -0.78f, 0.032f, 0.014f, 6)
        // Rear horned iron sight, trigger guard & sculpted stock pommel
        mb.addTaperedSpike(-0.065f, 0.135f, 0.16f, -0.098f, 0.23f, 0.21f, 0.026f, 0.007f, 4)
        mb.addTaperedSpike(0.065f, 0.135f, 0.16f, 0.098f, 0.23f, 0.21f, 0.026f, 0.007f, 4)
        mb.addBox(0f, -0.12f, 0.16f, 0.095f, 0.18f, 0.19f)
        mb.addBox(0f, -0.02f, 0.34f, 0.12f, 0.13f, 0.16f)
        return mb.build()
    }

    fun fppWeaponLancer(): MeshBuffer {
        val mb = MeshBuilder()
        // Elongated twin-rail void lance with accelerator fins & floating focus spires
        mb.addBox(0f, 0f, 0.06f, 0.16f, 0.165f, 0.64f)
        mb.addBox(0f, 0.105f, -0.04f, 0.075f, 0.05f, 0.62f)
        mb.addTaperedSpike(-0.088f, 0.022f, -0.06f, -0.058f, 0.022f, -1.24f, 0.046f, 0.009f, 4)
        mb.addTaperedSpike(0.088f, 0.022f, -0.06f, 0.058f, 0.022f, -1.24f, 0.046f, 0.009f, 4)
        mb.addTaperedSpike(0f, -0.045f, -0.14f, 0f, -0.015f, -1.04f, 0.036f, 0.008f, 4)
        // Magnetic accelerator collars along lance spine
        for (k in 0 until 3) {
            val zOff = -0.34f - k * 0.24f
            val w = 0.22f - k * 0.028f
            mb.addBox(0f, 0.022f, zOff, w, 0.095f, 0.065f)
        }
        mb.addTaperedSpike(-0.12f, 0.06f, 0.08f, -0.21f, 0.18f, 0.19f, 0.032f, 0.007f, 4)
        mb.addTaperedSpike(0.12f, 0.06f, 0.08f, 0.21f, 0.18f, 0.19f, 0.032f, 0.007f, 4)
        mb.addBox(0f, -0.105f, 0.15f, 0.085f, 0.165f, 0.18f)
        return mb.build()
    }

    fun fppWeaponReaper(): MeshBuffer {
        val mb = MeshBuilder()
        // Brutalist wide twin-barrel sawed scattergun with flared shrouds, skull-breakers & under-scythes
        mb.addBox(0f, 0.01f, 0.05f, 0.27f, 0.20f, 0.58f)
        mb.addBox(-0.082f, 0.055f, -0.36f, 0.105f, 0.105f, 0.56f)
        mb.addBox(0.082f, 0.055f, -0.36f, 0.105f, 0.105f, 0.56f)
        mb.addBox(0f, 0.055f, -0.58f, 0.30f, 0.135f, 0.08f)
        mb.addBox(0f, 0.055f, -0.30f, 0.28f, 0.12f, 0.06f)
        mb.addBox(0f, 0.135f, -0.06f, 0.12f, 0.045f, 0.54f)
        // Twin hooked reaper blades under barrels
        mb.addTaperedSpike(-0.14f, -0.04f, -0.14f, -0.20f, -0.12f, -0.80f, 0.048f, 0.009f, 4)
        mb.addTaperedSpike(0.14f, -0.04f, -0.14f, 0.20f, -0.12f, -0.80f, 0.048f, 0.009f, 4)
        mb.addTaperedSpike(0f, 0.14f, -0.54f, 0f, 0.22f, -0.62f, 0.025f, 0.006f, 4)
        mb.addBox(0f, -0.115f, 0.14f, 0.105f, 0.17f, 0.19f)
        return mb.build()
    }

    fun fppWeaponCantor(): MeshBuffer {
        val mb = MeshBuilder()
        // Cathedral bell resonator cannon with flared bronze mouth, harmonic rings & tuning-fork prongs
        mb.addBox(0f, 0f, 0.06f, 0.19f, 0.185f, 0.56f)
        mb.addBox(0f, 0.125f, -0.06f, 0.105f, 0.048f, 0.48f)
        mb.addLathe(
            floatArrayOf(0.055f, 0.115f, 0.155f, 0.205f, 0.185f),
            floatArrayOf(-0.16f, -0.32f, -0.48f, -0.62f, -0.66f),
            14
        )
        // Four cathedral tuning spires cradling the resonator mouth
        mb.addTaperedSpike(-0.16f, 0.08f, -0.08f, -0.22f, 0.19f, -0.86f, 0.036f, 0.01f, 4)
        mb.addTaperedSpike(0.16f, 0.08f, -0.08f, 0.22f, 0.19f, -0.86f, 0.036f, 0.01f, 4)
        mb.addTaperedSpike(-0.14f, -0.07f, -0.12f, -0.19f, -0.14f, -0.78f, 0.030f, 0.009f, 4)
        mb.addTaperedSpike(0.14f, -0.07f, -0.12f, 0.19f, -0.14f, -0.78f, 0.030f, 0.009f, 4)
        mb.addBox(0f, -0.105f, 0.15f, 0.095f, 0.165f, 0.18f)
        return mb.build()
    }

    fun enemyCultist(): MeshBuffer {
        val mb = MeshBuilder()
        // Tall flowing robes
        mb.addLathe(
            floatArrayOf(0.72f, 0.62f, 0.44f, 0.48f, 0.34f, 0.28f, 0.04f),
            floatArrayOf(-1.45f, -0.8f, -0.1f, 0.48f, 0.86f, 1.3f, 1.72f),
            8
        )
        // Floating sacrificial shoulder spikes
        mb.addTaperedSpike(-0.46f, 0.45f, 0f, -0.92f, 1.05f, -0.2f, 0.14f, 0.02f, 4)
        mb.addTaperedSpike(0.46f, 0.45f, 0f, 0.92f, 1.05f, -0.2f, 0.14f, 0.02f, 4)
        // Raised censer staff
        mb.addTaperedSpike(0.62f, -0.6f, 0.2f, 0.68f, 1.45f, 0.42f, 0.07f, 0.05f, 5)
        mb.addLathe(
            floatArrayOf(0.02f, 0.24f, 0.02f),
            floatArrayOf(1.9f, 1.58f, 1.25f),
            6, cx = 0.68f, cy = 0f, cz = 0.42f
        )
        return mb.build()
    }

    fun enemyWraith(): MeshBuffer {
        val mb = MeshBuilder()
        // Sleek floating tattered spectral shroud + horned skull mask
        mb.addLathe(
            floatArrayOf(0.04f, 0.34f, 0.48f, 0.24f, 0.44f, 0.28f, 0.03f),
            floatArrayOf(1.48f, 1.16f, 0.72f, 0.36f, -0.15f, -0.82f, -1.45f),
            8
        )
        // Twin swept void horns
        mb.addTaperedSpike(-0.18f, 1.18f, 0.06f, -0.44f, 1.72f, -0.35f, 0.09f, 0.015f, 4)
        mb.addTaperedSpike(0.18f, 1.18f, 0.06f, 0.44f, 1.72f, -0.35f, 0.09f, 0.015f, 4)
        // Twin curved assassin scythe blades extending forward
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.44f, 0.52f, 0.04f, side * 0.78f, 0.16f, 0.55f, 0.10f, 0.06f, 4)
            mb.addTaperedSpike(side * 0.78f, 0.16f, 0.55f, side * 0.42f, -0.36f, 1.28f, 0.065f, 0.012f, 4)
        }
        return mb.build()
    }

    fun enemyJuggernaut(): MeshBuffer {
        val mb = MeshBuilder()
        // Heavy stepped obsidian torso & armored leg pillars
        mb.addBox(0f, 0.55f, 0f, 1.55f, 1.35f, 1.15f)
        mb.addBox(-0.48f, -0.58f, 0f, 0.46f, 1.05f, 0.56f)
        mb.addBox(0.48f, -0.58f, 0f, 0.46f, 1.05f, 0.56f)
        // Crowned glowing head visor core
        mb.addLathe(
            floatArrayOf(0.05f, 0.36f, 0.44f, 0.28f),
            floatArrayOf(1.75f, 1.52f, 1.26f, 1.08f),
            8
        )
        // Massive spiked shoulder monoliths + heavy gauntlets
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.78f, 0.85f, 0f, side * 1.48f, 1.92f, -0.18f, 0.32f, 0.05f, 4)
            mb.addBox(side * 1.08f, 0.10f, 0.42f, 0.44f, 0.92f, 0.56f)
            mb.addTaperedSpike(side * 1.08f, -0.25f, 0.55f, side * 1.12f, -0.78f, 0.82f, 0.18f, 0.03f, 4)
        }
        return mb.build()
    }

    fun enemySapper(): MeshBuffer {
        val mb = MeshBuilder()
        // Compact armoured saboteur with a sealed visor and paired mine canisters.
        mb.addBox(0f, 0.18f, 0f, 0.92f, 1.25f, 0.62f)
        mb.addLathe(
            floatArrayOf(0.06f, 0.30f, 0.38f, 0.26f, 0.05f),
            floatArrayOf(1.48f, 1.28f, 1.02f, 0.78f, 0.68f),
            8
        )
        mb.addBox(-0.54f, 0.15f, 0.05f, 0.22f, 0.76f, 0.28f)
        mb.addBox(0.54f, 0.15f, 0.05f, 0.22f, 0.76f, 0.28f)
        mb.addBox(-0.36f, -0.55f, 0f, 0.28f, 0.58f, 0.32f)
        mb.addBox(0.36f, -0.55f, 0f, 0.28f, 0.58f, 0.32f)
        for (side in -1..1 step 2) {
            mb.addLathe(
                floatArrayOf(0.05f, 0.20f, 0.23f, 0.12f),
                floatArrayOf(-0.02f, -0.16f, -0.45f, -0.62f),
                6, cx = side * 0.62f, cy = 0.25f, cz = 0.12f
            )
            mb.addTaperedSpike(side * 0.44f, 0.42f, -0.10f, side * 0.62f, 0.88f, -0.30f, 0.11f, 0.02f, 4)
        }
        return mb.build()
    }

    fun enemyMortar(): MeshBuffer {
        val mb = MeshBuilder()
        // Stationary artillery idol: broad anchored base, elevated barrel and dorsal mortar tubes.
        mb.addLathe(
            floatArrayOf(0.38f, 0.72f, 0.92f, 0.78f, 0.50f, 0.35f),
            floatArrayOf(-0.82f, -0.58f, -0.20f, 0.28f, 0.72f, 1.05f),
            10
        )
        mb.addBox(0f, 0.48f, -0.18f, 0.76f, 0.52f, 0.92f)
        mb.addTaperedSpike(0f, 0.68f, -0.35f, 0f, 1.12f, -1.42f, 0.34f, 0.22f, 8)
        mb.addLathe(
            floatArrayOf(0.22f, 0.28f, 0.24f, 0.18f),
            floatArrayOf(0.72f, 0.90f, 1.16f, 1.34f),
            8, cx = -0.48f, cz = 0.08f
        )
        mb.addLathe(
            floatArrayOf(0.22f, 0.28f, 0.24f, 0.18f),
            floatArrayOf(0.72f, 0.90f, 1.16f, 1.34f),
            8, cx = 0.48f, cz = 0.08f
        )
        for (i in 0 until 6) {
            val a = i * (PI.toFloat() * 2f / 6f)
            mb.addTaperedSpike(cos(a) * 0.66f, -0.02f, sin(a) * 0.66f, cos(a) * 0.95f, 0.15f, sin(a) * 0.95f, 0.12f, 0.02f, 4)
        }
        return mb.build()
    }

    fun enemyRiftweaver(): MeshBuffer {
        val mb = MeshBuilder()
        // Floating void priest wrapped in a broken rotating lattice of rift tendrils.
        mb.addLathe(
            floatArrayOf(0.04f, 0.28f, 0.54f, 0.48f, 0.30f, 0.06f),
            floatArrayOf(1.72f, 1.34f, 0.72f, 0.18f, -0.52f, -1.05f),
            9
        )
        mb.addLathe(
            floatArrayOf(0.05f, 0.30f, 0.38f, 0.02f),
            floatArrayOf(2.08f, 1.82f, 1.53f, 1.32f),
            9
        )
        for (i in 0 until 9) {
            val a = i * (PI.toFloat() * 2f / 9f)
            val sx = cos(a); val sz = sin(a)
            mb.addTaperedSpike(sx * 0.32f, 0.25f, sz * 0.32f, sx * 1.18f, -0.28f, sz * 1.18f, 0.19f, 0.08f, 5)
            mb.addTaperedSpike(sx * 1.18f, -0.28f, sz * 1.18f, sx * 1.55f, -1.12f, sz * 1.55f, 0.08f, 0.015f, 5)
        }
        return mb.build()
    }

    fun enemyHarpooner(): MeshBuffer {
        val mb = MeshBuilder()
        // Lean chain hunter with shoulder winch, hooked arm and long forward harpoon.
        mb.addLathe(
            floatArrayOf(0.05f, 0.35f, 0.43f, 0.28f, 0.05f),
            floatArrayOf(1.78f, 1.48f, 0.86f, 0.18f, -0.84f),
            8
        )
        mb.addBox(0f, 0.48f, 0f, 0.98f, 0.52f, 0.62f)
        mb.addTaperedSpike(0.36f, 0.55f, -0.05f, 0.55f, 1.05f, -0.18f, 0.22f, 0.04f, 5)
        mb.addBox(-0.42f, 0.10f, 0.08f, 0.24f, 0.62f, 0.24f)
        mb.addTaperedSpike(0.20f, 0.30f, -0.22f, 0.08f, 0.12f, -1.12f, 0.12f, 0.035f, 5)
        mb.addTaperedSpike(0.08f, 0.12f, -1.12f, 0f, 0.06f, -1.75f, 0.10f, 0.005f, 5)
        for (i in 0 until 7) {
            val a = i * 0.58f
            mb.addTaperedSpike(-0.38f + i * 0.12f, 0.78f + sin(a) * 0.08f, 0.30f,
                -0.32f + i * 0.12f, 0.48f + sin(a + 0.5f) * 0.12f, 0.62f, 0.035f, 0.02f, 4)
        }
        return mb.build()
    }

    fun enemyGatekeeper(): MeshBuffer {
        val mb = MeshBuilder()
        // Oversized gate sentinel: monumental torso, sealed face, layered stone pauldrons and crown.
        mb.addBox(0f, 0.62f, 0f, 2.25f, 2.10f, 1.32f)
        mb.addBox(0f, 1.55f, -0.04f, 1.35f, 0.78f, 1.02f)
        mb.addLathe(
            floatArrayOf(0.08f, 0.58f, 0.72f, 0.48f, 0.10f),
            floatArrayOf(2.20f, 1.98f, 1.72f, 1.48f, 1.36f),
            10
        )
        mb.addBox(-0.62f, -0.58f, 0f, 0.72f, 1.18f, 0.86f)
        mb.addBox(0.62f, -0.58f, 0f, 0.72f, 1.18f, 0.86f)
        for (side in -1..1 step 2) {
            mb.addBox(side * 1.35f, 0.95f, 0f, 0.82f, 1.25f, 1.30f)
            mb.addTaperedSpike(side * 1.45f, 1.24f, 0f, side * 2.05f, 2.20f, -0.28f, 0.30f, 0.03f, 5)
            mb.addTaperedSpike(side * 0.82f, -0.06f, 0.50f, side * 0.90f, -1.20f, 0.90f, 0.23f, 0.02f, 5)
        }
        // Crown arch and an open circular gate framed behind the head.
        for (i in 0 until 24) {
            val a0 = i * (PI.toFloat() * 2f / 24f)
            val a1 = (i + 1) * (PI.toFloat() * 2f / 24f)
            mb.addTaperedSpike(cos(a0) * 2.1f, 2.1f + sin(a0) * 2.1f, -0.35f,
                cos(a1) * 2.1f, 2.1f + sin(a1) * 2.1f, -0.35f, 0.12f, 0.12f, 4)
        }
        for (i in -2..2) {
            mb.addTaperedSpike(i * 0.28f, 2.35f, 0f, i * 0.48f, 3.25f - kotlin.math.abs(i) * 0.18f, -0.22f, 0.16f, 0.015f, 4)
        }
        return mb.build()
    }

    fun distantSpire(): MeshBuffer {
        val mb = MeshBuilder()
        // Jagged twisted abyssal monolith spire beyond the arena threshold
        mb.addLathe(
            floatArrayOf(2.8f, 2.3f, 1.55f, 1.15f, 0.45f, 0.06f),
            floatArrayOf(-16f, -4f, 8f, 22f, 36f, 52f),
            5
        )
        mb.addTaperedSpike(-1.1f, 6f, 0.4f, -2.6f, 28f, -0.6f, 0.55f, 0.06f, 4)
        mb.addTaperedSpike(1.1f, 10f, -0.4f, 2.4f, 34f, 0.5f, 0.48f, 0.05f, 4)
        return mb.build()
    }

    fun enemyArchon(): MeshBuffer {
        val mb = MeshBuilder()
        // Titanic crowned central eye core
        mb.addLathe(
            floatArrayOf(0.08f, 0.95f, 1.52f, 1.15f, 0.45f, 0.08f),
            floatArrayOf(1.95f, 1.2f, 0.0f, -1.05f, -1.85f, -2.2f),
            12
        )
        // Crown spires above the eye
        for (i in -2..2) {
            val a = i * 0.34f
            mb.addTaperedSpike(sin(a) * 0.95f, 1.2f, 0f, sin(a) * 1.45f, 2.55f - kotlin.math.abs(i) * 0.28f, -0.2f, 0.18f, 0.02f, 4)
        }
        // Two colossal interlocking brass halo rings
        val segs = 20
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI * 2.0).toFloat()
            val a1 = ((i + 1).toFloat() / segs) * (PI * 2.0).toFloat()
            mb.addTaperedSpike(
                cos(a0) * 2.35f, sin(a0) * 2.35f, 0f,
                cos(a1) * 2.35f, sin(a1) * 2.35f, 0f,
                0.13f, 0.13f, 4
            )
            mb.addTaperedSpike(
                cos(a0) * 2.85f, sin(a0) * 0.85f, sin(a0) * 2.65f,
                cos(a1) * 2.85f, sin(a1) * 0.85f, sin(a1) * 2.65f,
                0.09f, 0.09f, 4
            )
        }
        // Sweeping obsidian wing-spires
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 1.2f, 0.4f, -0.2f, side * 3.8f, 2.1f, -1.1f, 0.48f, 0.04f, 4)
            mb.addTaperedSpike(side * 1.1f, -0.3f, -0.2f, side * 3.2f, -1.4f, -0.9f, 0.42f, 0.04f, 4)
        }
        // 8 long writhing abyssal tentacles descending downward
        for (i in 0 until 8) {
            val a = (i.toFloat() / 8f) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            val mx = ca * 1.65f; val mz = sa * 1.65f
            mb.addTaperedSpike(ca * 0.72f, -0.95f, sa * 0.72f, mx, -2.35f, mz, 0.28f, 0.16f, 5)
            mb.addTaperedSpike(mx, -2.35f, mz, ca * 1.1f, -3.95f, sa * 1.1f, 0.16f, 0.03f, 5)
        }
        return mb.build()
    }

    fun brazier(): MeshBuffer {
        val mb = MeshBuilder()
        // Heavy forged iron pedestal & deep wide fire bowl
        mb.addLathe(
            floatArrayOf(1.08f, 0.96f, 0.56f, 0.36f, 0.42f, 0.68f, 1.24f, 1.38f, 1.12f, 0.72f),
            floatArrayOf(0f, 0.28f, 0.55f, 1.15f, 1.75f, 2.02f, 2.26f, 2.58f, 2.52f, 2.24f),
            8
        )
        // 3 heavy splayed iron tripod buttress legs
        for (i in 0 until 3) {
            val a = (i / 3f) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            mb.addTaperedSpike(ca * 0.42f, 1.92f, sa * 0.42f, ca * 1.18f, 0.02f, sa * 1.18f, 0.16f, 0.22f, 4)
        }
        // 6 menacing gothic rim spikes cradling the live flame
        for (i in 0 until 6) {
            val a = (i / 6f) * (PI * 2.0).toFloat() + 0.26f
            val ca = cos(a); val sa = sin(a)
            mb.addTaperedSpike(ca * 1.24f, 2.48f, sa * 1.24f, ca * 1.48f, 3.18f, sa * 1.48f, 0.12f, 0.02f, 4)
        }
        return mb.build()
    }

    fun brazierFlame(): MeshBuffer {
        val mb = MeshBuilder()
        // Central blazing core tongue
        mb.addLathe(
            floatArrayOf(0.84f, 0.72f, 0.46f, 0.22f, 0.03f),
            floatArrayOf(2.28f, 2.68f, 3.25f, 3.85f, 4.35f),
            8
        )
        // 5 swirling outer flame licks
        for (i in 0 until 5) {
            val a = (i / 5f) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            val lean = (i % 2 * 2 - 1) * 0.22f
            mb.addTaperedSpike(
                ca * 0.48f, 2.34f, sa * 0.48f,
                ca * 0.18f - sa * lean, 3.55f + (i % 2) * 0.45f, sa * 0.18f + ca * lean,
                0.30f, 0.02f, 4
            )
        }
        return mb.build()
    }

    fun arcanePylon(): MeshBuffer {
        val mb = MeshBuilder()
        mb.addLathe(
            floatArrayOf(1.25f, 0.92f, 0.58f, 0.42f, 0.06f),
            floatArrayOf(0f, 0.8f, 4.2f, 6.2f, 7.6f),
            6
        )
        // Floating sigil crown around top
        mb.addLathe(
            floatArrayOf(0.04f, 0.55f, 0.04f),
            floatArrayOf(9.4f, 8.6f, 7.8f),
            4
        )
        return mb.build()
    }

    fun octahedron(r: Float, h: Float): MeshBuffer {
        val mb = MeshBuilder()
        mb.addLathe(floatArrayOf(0.02f, r, 0.02f), floatArrayOf(h, 0f, -h), 4)
        return mb.build()
    }

    fun sphere(radius: Float, stacks: Int, slices: Int): MeshBuffer {
        val mb = MeshBuilder()
        val radii = FloatArray(stacks + 1)
        val heights = FloatArray(stacks + 1)
        for (i in 0..stacks) {
            val phi = (i.toFloat() / stacks) * PI.toFloat()
            radii[i] = sin(phi) * radius
            heights[i] = cos(phi) * radius
        }
        mb.addLathe(radii, heights, slices)
        return mb.build()
    }

    fun coneOpen(topR: Float, botR: Float, height: Float, seg: Int): MeshBuffer {
        val mb = MeshBuilder()
        mb.addLathe(floatArrayOf(topR, botR), floatArrayOf(height, 0f), seg)
        return mb.build()
    }

    fun pedestal(): MeshBuffer {
        val mb = MeshBuilder()
        mb.addLathe(
            floatArrayOf(2.4f, 2.15f, 1.55f, 1.78f, 1.85f, 0.05f),
            floatArrayOf(-1.6f, -1.2f, -0.5f, -0.18f, 0f, 0f),
            8
        )
        return mb.build()
    }

    fun fullscreenQuad(): MeshBuffer {
        val verts = floatArrayOf(
            -1f, -1f, 0f, 0f, 0f, 1f, 0f, 0f,
            1f, -1f, 0f, 0f, 0f, 1f, 1f, 0f,
            1f, 1f, 0f, 0f, 0f, 1f, 1f, 1f,
            -1f, 1f, 0f, 0f, 0f, 1f, 0f, 1f
        )
        val inds = intArrayOf(0, 1, 2, 0, 2, 3)
        return MeshBuffer(verts, inds)
    }

    fun fppWeaponSunburst(): MeshBuffer {
        val mb = MeshBuilder()
        // Sleek golden carbine with twin crescent shroud blades, star sight & radial fins
        mb.addBox(0f, 0.01f, 0.03f, 0.145f, 0.145f, 0.62f)
        mb.addBox(0f, 0.115f, -0.08f, 0.075f, 0.042f, 0.60f)
        mb.addBox(0f, 0.02f, -0.48f, 0.085f, 0.085f, 0.46f)
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.092f, 0.045f, -0.06f, side * 0.175f, 0.115f, -0.74f, 0.036f, 0.009f, 4)
            mb.addTaperedSpike(side * 0.092f, -0.02f, -0.10f, side * 0.145f, -0.075f, -0.62f, 0.032f, 0.009f, 4)
        }
        mb.addBox(0f, 0.02f, -0.62f, 0.16f, 0.10f, 0.055f)
        mb.addTaperedSpike(0f, 0.145f, -0.35f, 0f, 0.23f, -0.40f, 0.026f, 0.005f, 4)
        mb.addBox(0f, -0.10f, 0.15f, 0.085f, 0.155f, 0.16f)
        return mb.build()
    }

    fun fppWeaponMortar(): MeshBuffer {
        val mb = MeshBuilder()
        // Heavy sacrificial runic mortar cannon with spiked muzzle collar & side fuel cells
        mb.addBox(0f, 0f, 0.05f, 0.24f, 0.22f, 0.58f)
        mb.addBox(-0.14f, 0.01f, 0.02f, 0.06f, 0.14f, 0.40f)
        mb.addBox(0.14f, 0.01f, 0.02f, 0.06f, 0.14f, 0.40f)
        mb.addLathe(
            floatArrayOf(0.085f, 0.135f, 0.145f, 0.18f, 0.125f),
            floatArrayOf(-0.16f, -0.34f, -0.54f, -0.68f, -0.71f),
            12
        )
        for (i in 0 until 6) {
            val a = (i / 6f) * (PI * 2.0).toFloat() + 0.3f
            val ca = cos(a); val sa = sin(a)
            mb.addTaperedSpike(ca * 0.155f, sa * 0.155f + 0.02f, -0.42f, ca * 0.23f, sa * 0.23f + 0.02f, -0.82f, 0.042f, 0.009f, 4)
        }
        mb.addBox(0f, -0.125f, 0.15f, 0.115f, 0.175f, 0.18f)
        return mb.build()
    }

    fun fppWeaponBastion(): MeshBuffer {
        val mb = MeshBuilder()
        // Ornate warded bastion scepter-gun with twin shield plates, crown spire & focus crystal
        mb.addBox(0f, 0f, 0.08f, 0.16f, 0.16f, 0.54f)
        mb.addTaperedSpike(0f, 0.02f, -0.18f, 0f, 0.04f, -0.92f, 0.075f, 0.018f, 6)
        mb.addBox(-0.145f, 0.03f, -0.38f, 0.048f, 0.20f, 0.38f)
        mb.addBox(0.145f, 0.03f, -0.38f, 0.048f, 0.20f, 0.38f)
        mb.addTaperedSpike(-0.145f, 0.12f, -0.54f, -0.17f, 0.16f, -0.78f, 0.03f, 0.008f, 4)
        mb.addTaperedSpike(0.145f, 0.12f, -0.54f, 0.17f, 0.16f, -0.78f, 0.03f, 0.008f, 4)
        mb.addLathe(floatArrayOf(0.01f, 0.085f, 0.01f), floatArrayOf(0.13f, 0.02f, -0.09f), 4, cx = 0f, cy = 0.03f, cz = -0.62f)
        mb.addBox(0f, -0.11f, 0.15f, 0.085f, 0.165f, 0.16f)
        return mb.build()
    }

    fun fppWeaponCoreRing(): MeshBuffer {
        val mb = MeshBuilder()
        // Floating octagonal rune ring + orbiting diamond shards around Z-axis (drawn around barrel)
        val segs = 8
        val r = 0.20f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI * 2.0).toFloat()
            val a1 = ((i + 1).toFloat() / segs) * (PI * 2.0).toFloat()
            mb.addTaperedSpike(
                cos(a0) * r, sin(a0) * r, 0f,
                cos(a1) * r, sin(a1) * r, 0f,
                0.016f, 0.016f, 4
            )
            if (i % 2 == 0) {
                mb.addTaperedSpike(
                    cos(a0) * (r + 0.015f), sin(a0) * (r + 0.015f), 0f,
                    cos(a0) * (r + 0.075f), sin(a0) * (r + 0.075f), -0.04f,
                    0.022f, 0.004f, 4
                )
            }
        }
        return mb.build()
    }

    fun fppMuzzleFlare(): MeshBuffer {
        val mb = MeshBuilder()
        // Multi-fin cosmic muzzle flash star-cone pointing -Z from origin
        mb.addTaperedSpike(0f, 0f, 0.02f, 0f, 0f, -0.46f, 0.095f, 0.008f, 6)
        for (i in 0 until 6) {
            val a = (i.toFloat() / 6f) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            val wingLen = if (i % 2 == 0) 0.28f else 0.19f
            mb.addTaperedSpike(0f, 0f, 0f, ca * wingLen, sa * wingLen, -0.14f, 0.042f, 0.006f, 4)
        }
        return mb.build()
    }

    fun enemyLeech(): MeshBuffer {
        val mb = MeshBuilder()
        // Sleek segmented blood-swarm rusher with twin curved fangs
        mb.addBox(0f, 0.18f, 0.08f, 0.58f, 0.34f, 0.96f)
        mb.addBox(0f, 0.22f, -0.45f, 0.40f, 0.26f, 0.52f)
        mb.addTaperedSpike(-0.18f, 0.18f, 0.50f, -0.28f, 0.08f, 1.05f, 0.09f, 0.015f, 4)
        mb.addTaperedSpike(0.18f, 0.18f, 0.50f, 0.28f, 0.08f, 1.05f, 0.09f, 0.015f, 4)
        mb.addTaperedSpike(0f, 0.34f, 0.10f, 0f, 0.78f, -0.35f, 0.14f, 0.02f, 4)
        return mb.build()
    }

    fun enemySeraph(): MeshBuffer {
        val mb = MeshBuilder()
        // Hovering fallen seraph with radiant halo & 4 blade-wings
        mb.addLathe(
            floatArrayOf(0.04f, 0.38f, 0.52f, 0.36f, 0.22f, 0.04f),
            floatArrayOf(1.48f, 1.12f, 0.58f, -0.12f, -0.95f, -1.55f),
            8
        )
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.36f, 0.65f, -0.05f, side * 1.95f, 1.55f, -0.35f, 0.22f, 0.03f, 4)
            mb.addTaperedSpike(side * 0.32f, 0.22f, -0.05f, side * 1.62f, -0.48f, -0.28f, 0.18f, 0.03f, 4)
        }
        val segs = 12
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI * 2.0).toFloat()
            val a1 = ((i + 1).toFloat() / segs) * (PI * 2.0).toFloat()
            mb.addTaperedSpike(cos(a0) * 0.65f, 1.72f, sin(a0) * 0.65f, cos(a1) * 0.65f, 1.72f, sin(a1) * 0.65f, 0.06f, 0.06f, 4)
        }
        return mb.build()
    }

    fun enemySentinel(): MeshBuffer {
        val mb = MeshBuilder()
        // Armored octagonal floating ember turret with 4 protruding barrels
        mb.addLathe(
            floatArrayOf(0.08f, 0.92f, 1.05f, 0.85f, 0.10f),
            floatArrayOf(1.38f, 0.86f, 0.0f, -0.82f, -1.35f),
            8
        )
        for (i in 0 until 4) {
            val a = (i / 4f) * (PI * 2.0).toFloat()
            val ca = cos(a); val sa = sin(a)
            mb.addTaperedSpike(ca * 0.85f, 0.05f, sa * 0.85f, ca * 1.65f, 0.05f, sa * 1.65f, 0.16f, 0.10f, 6)
        }
        return mb.build()
    }

    fun miniBossHerald(): MeshBuffer {
        val mb = MeshBuilder()
        // Towering winged ember champion with horned helm & burning crest
        mb.addLathe(
            floatArrayOf(0.06f, 0.56f, 0.88f, 0.54f, 0.68f, 0.18f),
            floatArrayOf(2.15f, 1.70f, 0.95f, 0.15f, -1.15f, -1.85f),
            10
        )
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.35f, 1.75f, 0.05f, side * 0.85f, 2.55f, -0.25f, 0.14f, 0.02f, 4)
            mb.addTaperedSpike(side * 0.68f, 1.05f, -0.1f, side * 2.65f, 2.15f, -0.75f, 0.38f, 0.04f, 4)
            mb.addTaperedSpike(side * 0.62f, 0.45f, -0.1f, side * 2.15f, -0.55f, -0.60f, 0.30f, 0.04f, 4)
        }
        return mb.build()
    }

    fun miniBossMatriarch(): MeshBuffer {
        val mb = MeshBuilder()
        // Colossal arachnid matriarch with bloated crowned abdomen and 8 jagged legs
        mb.addBox(0f, 0.45f, -0.35f, 1.85f, 1.15f, 2.15f)
        mb.addLathe(
            floatArrayOf(0.10f, 0.78f, 0.96f, 0.58f),
            floatArrayOf(1.65f, 1.15f, 0.55f, 0.05f),
            8, cx = 0f, cy = 0f, cz = 0.68f
        )
        for (side in -1..1 step 2) {
            mb.addTaperedSpike(side * 0.35f, 0.45f, 1.15f, side * 0.55f, 0.25f, 1.95f, 0.18f, 0.03f, 4)
            for (k in -1..2) {
                val zOff = k * 0.52f - 0.15f
                val kx = side * 1.95f
                val ky = 1.25f
                val kz = zOff * 1.15f
                mb.addTaperedSpike(side * 0.75f, 0.45f, zOff, kx, ky, kz, 0.18f, 0.11f, 4)
                mb.addTaperedSpike(kx, ky, kz, side * 2.55f, -1.05f, zOff * 1.4f, 0.11f, 0.03f, 4)
            }
        }
        return mb.build()
    }

    fun miniBossInquisitor(): MeshBuffer {
        val mb = MeshBuilder()
        // Towering robed Void Inquisitor with triple-horned crown & void crosier
        mb.addLathe(
            floatArrayOf(0.98f, 0.84f, 0.62f, 0.74f, 0.52f, 0.42f, 0.06f),
            floatArrayOf(-1.85f, -1.0f, -0.1f, 0.65f, 1.28f, 1.85f, 2.55f),
            10
        )
        for (i in -1..1) {
            mb.addTaperedSpike(i * 0.24f, 1.75f, 0f, i * 0.48f, 2.85f, -0.12f, 0.13f, 0.02f, 4)
        }
        mb.addTaperedSpike(-0.68f, 0.72f, 0f, -1.48f, 1.65f, -0.2f, 0.22f, 0.03f, 4)
        mb.addTaperedSpike(0.68f, 0.72f, 0f, 1.48f, 1.65f, -0.2f, 0.22f, 0.03f, 4)
        mb.addTaperedSpike(0.88f, -0.9f, 0.25f, 0.96f, 2.25f, 0.45f, 0.10f, 0.06f, 6)
        return mb.build()
    }

    fun roguelikeShrine(): MeshBuffer {
        val mb = MeshBuilder()
        // Gothic altar plinth + floating diamond prism
        mb.addLathe(
            floatArrayOf(1.15f, 0.95f, 0.55f, 0.78f, 0.12f),
            floatArrayOf(0f, 0.45f, 1.25f, 1.55f, 1.62f),
            6
        )
        mb.addLathe(
            floatArrayOf(0.03f, 0.52f, 0.03f),
            floatArrayOf(3.05f, 2.38f, 1.72f),
            4
        )
        return mb.build()
    }
}
