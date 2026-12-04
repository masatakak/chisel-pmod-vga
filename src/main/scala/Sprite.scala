/*
 * This code is a minimal hardware described in Chisel.
 *
 * display VGA
 */
package pmodvga

import chisel3._
import chisel3.util._

/*
 sprite
 */
class Sprite(l: Layout) extends Module {
  val io = IO(new Bundle {
    val hindex = Input(UInt(12.W))
    val vindex = Input(UInt(12.W))
    val update = Input(UInt(1.W))
    val red    = Output(UInt(4.W))
    val green  = Output(UInt(4.W))
    val blue   = Output(UInt(4.W))
    val valid  = Output(UInt(1.W))
  })

  // Sprite size
  val boxWidth  = 64
  val boxHeight = 32

  // Layout
  val areaMinX = l.areaX
  val areaMinY = l.areaY
  val areaMaxX = l.areaX + l.areaW - boxWidth
  val areaMaxY = l.areaY + l.areaH - boxHeight

  // Start position
  val boxInitX = areaMinX
  val boxInitY = areaMaxY - boxHeight

  // Sprite position and direction
  val boxXReg = RegInit(UInt(12.W), boxInitX.U)
  val boxYReg = RegInit(UInt(12.W), boxInitY.U)
  val boxDirXReg = RegInit(1.U(1.W))
  val boxDirYReg = RegInit(1.U(1.W))

  // Sprite image: raw RGB file (8 bits per color, R G B R G B ..., no header)
  // made by ImageMagick: magick ufo.png -depth 8 ufo-64x32.rgb
  def loadRgb(path: String, width: Int, height: Int): Seq[(Int, Int, Int)] = {
    val bytes = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path))
    require(bytes.length == width * height * 3,
      s"$path: ${bytes.length} bytes, expected ${width * height * 3} (${width}x${height}x3)")

    bytes.map(_ & 0xff).grouped(3).map { case Array(r, g, b) => (r, g, b) }.toSeq
  }
  val pixels = loadRgb("image/ufo-simple-64x32.rgb", boxWidth, boxHeight)
  val imageRed   = VecInit(pixels.map { case (r, _, _) => (r >> 4).U(4.W) })  // keep the top 4 bits
  val imageGreen = VecInit(pixels.map { case (_, g, _) => (g >> 4).U(4.W) })
  val imageBlue  = VecInit(pixels.map { case (_, _, b) => (b >> 4).U(4.W) })

    /* Update box coordinate */
  when (io.update === 1.U) {
    boxXReg := Mux(boxDirXReg === 1.U, boxXReg + 1.U, boxXReg - 1.U)
    boxYReg := Mux(boxDirYReg === 1.U, boxYReg + 1.U, boxYReg - 1.U)
    boxDirXReg := Mux(boxDirXReg === 1.U && boxXReg === (areaMaxX.U - 1.U), 0.U,
                  Mux(boxDirXReg === 0.U && boxXReg === (areaMinX.U + 1.U), 1.U, boxDirXReg))
    boxDirYReg := Mux(boxDirYReg === 1.U && boxYReg === (areaMaxY.U - 1.U), 0.U,
                  Mux(boxDirYReg === 0.U && boxYReg === (areaMinY.U + 1.U), 1.U, boxDirYReg))
  }

  val inBox = Mux(io.hindex >= boxXReg && io.hindex < (boxXReg + boxWidth.U) &&
                  io.vindex >= boxYReg && io.vindex < (boxYReg + boxHeight.U), 1.U, 0.U)

  when (inBox === 1.U) {
    val dy = io.vindex - boxYReg          // 0..31 inside the box
    val dx = io.hindex - boxXReg          // 0..63 inside the box
    val index = Cat(dy(4, 0), dx(5, 0))
    io.red := imageRed(index)
    io.green := imageGreen(index)
    io.blue := imageBlue(index)
    io.valid := 1.U
  } .otherwise {
    io.red := 0.U
    io.green := 0.U
    io.blue := 0.U
    io.valid := 0.U
  }
}


