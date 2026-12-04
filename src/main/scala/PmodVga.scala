/*
 * VGA display demo with Pmod VGA
 */
package pmodvga

import circt.stage.ChiselStage

import chisel3._
import chisel3.util._


/**
 *  VGA component.
 */

class PmodVga(t: VgaTiming, l: Layout, useSprite: Boolean = true) extends Module {
  val io = IO(new Bundle {
    val btn0  = Input(UInt(1.W))
    val btn1  = Input(UInt(1.W))
    val hsync = Output(UInt(1.W))
    val vsync = Output(UInt(1.W))
    val red   = Output(UInt(4.W))
    val green = Output(UInt(4.W))
    val blue  = Output(UInt(4.W))
  })

  /*
   * Generate back ground color
  */
  def getRed(hcount: UInt, vcount: UInt, mode: UInt): UInt = {
    Mux(mode === 0.U, Mux(vcount(5) === 1.U, vcount(4, 1), 0.U),
    Mux(mode === 1.U, Mux(hcount(5) === 1.U, hcount(4, 1), 0.U),
    Mux(mode === 2.U, Mux(vcount(5) === 1.U, vcount(4, 1), 0.U)
                    + Mux(hcount(5) === 1.U, hcount(4, 1), 0.U),
    Mux(hcount(5) === 1.U, 15.U, 0.U))))
  }
  def getGreen(hcount: UInt, vcount: UInt, mode: UInt): UInt = {
    Mux(mode === 0.U, Mux(vcount(6) === 1.U, vcount(4, 1), 0.U),
    Mux(mode === 1.U, Mux(hcount(6) === 1.U, hcount(4, 1), 0.U),
    Mux(mode === 2.U, Mux(vcount(6) === 1.U, vcount(4, 1), 0.U)
                    + Mux(hcount(6) === 1.U, hcount(4, 1), 0.U),
    Mux(hcount(6) === 1.U, 15.U, 0.U))))
  }
  def getBlue(hcount: UInt, vcount: UInt, mode: UInt): UInt = {
    val color =
    Mux(mode === 0.U, Mux(vcount(7) === 1.U, vcount(4, 1), 0.U),
    Mux(mode === 1.U, Mux(hcount(7) === 1.U, hcount(4, 1), 0.U),
    Mux(mode === 2.U, Mux(vcount(7) === 1.U, vcount(4, 1), 0.U)
                    + Mux(hcount(7) === 1.U, hcount(4, 1), 0.U),
    Mux(hcount(7) === 1.U, 15.U, 0.U))))
    val new_color = color
    new_color
  }

  /* Display parameters */
  val hDispWidth  = (t.hDispWidth).U(12.W)
  val hFrontPorch = (t.hFrontPorch).U(12.W)
  val hSyncWidth  = (t.hSyncWidth).U(12.W)
  val hTotal      = (t.hTotal).U(12.W)

  val vDispWidth  = (t.vDispWidth).U(12.W)
  val vFrontPorch = (t.vFrontPorch).U(12.W)
  val vSyncWidth  = (t.vSyncWidth).U(12.W)
  val vTotal      = (t.vTotal).U(12.W)

  /* Horizontal timing */
  val hCount = RegInit(0.U(12.W))
  hCount := Mux(hCount < (hTotal - 1.U), hCount + 1.U, 0.U)

  val hsyncReg = RegInit(1.U(1.W))
  hsyncReg := Mux((hCount >= (hDispWidth + hFrontPorch - 1.U)) &&
                  (hCount <  (hDispWidth + hFrontPorch + hSyncWidth - 1.U)),
		              0.U, 1.U)
  io.hsync := hsyncReg

  /* Vertical timing */
  val vCount = RegInit(0.U(12.W))
  val vsyncReg = RegInit(1.U(1.W))

  when (hCount === (hDispWidth + hFrontPorch - 1.U)) {
    vCount := Mux(vCount < (vTotal - 1.U), vCount + 1.U, 0.U)
    vsyncReg := Mux((vCount >= (vDispWidth + vFrontPorch - 1.U)) &&
                    (vCount <  (vDispWidth + vFrontPorch + vSyncWidth - 1.U)),
		    0.U, 1.U)
  }
  io.vsync := vsyncReg

  /* V Update timing */
  val vsyncShiftReg = RegNext(vsyncReg)
  val vPulse = vsyncReg === 1.U && vsyncShiftReg === 0.U
  val vUpdateTrigger = Mux(vsyncReg === 1.U && vsyncShiftReg === 0.U, 1.U, 0.U)

  /* button */
  val syncBtn0 = RegNext(RegNext(io.btn0))
  val syncBtn1 = RegNext(RegNext(io.btn1))
  val btnEvent0 = syncBtn0 === 1.U
  val btnEvent1 = syncBtn1 === 1.U

  val btnFSM0 = Module(new ButtonFSM())
  btnFSM0.io.buttonEvent <> btnEvent0
  btnFSM0.io.pulse <> vPulse
  val btnMode0 = btnFSM0.io.mode

  /* Moving box */
  val spValid = WireDefault(0.U(1.W))    // no sprite by default
  val spRed   = WireDefault(0.U(4.W))
  val spGreen = WireDefault(0.U(4.W))
  val spBlue  = WireDefault(0.U(4.W))

  if (useSprite) {
    val box = Module(new Sprite(l))
    box.io.hindex := hCount
    box.io.vindex := vCount
    box.io.update := vUpdateTrigger
    spValid := box.io.valid
    spRed   := box.io.red
    spGreen := box.io.green
    spBlue  := box.io.blue
  }

  /* Layout */
  val areaX1  = (l.areaX).U(12.W)
  val areaY1  = (l.areaY).U(12.W)
  val areaX2  = (l.areaX + l.areaW).U(12.W)
  val areaY2  = (l.areaY + l.areaH).U(12.W)

  /* RGB data */
  val active = Mux(hCount < hDispWidth && vCount < vDispWidth, 1.U, 0.U)
  val redReg = RegInit(0.U(4.W))
  val greenReg = RegInit(0.U(4.W))
  val blueReg = RegInit(0.U(4.W))

   when (active === 1.U) {
    redReg  := Mux(spValid === 1.U, spRed,  // sprite
               Mux(hCount >= areaX1 && hCount < areaX2 && vCount >= areaY1 && vCount < areaY2, 0.U,   // Moving box area
               Mux(hCount < hDispWidth && vCount < vDispWidth, getRed(hCount, vCount, btnMode0), 0.U)))

    blueReg  := Mux(spValid === 1.U, spBlue,  // sprite
                Mux(hCount >= areaX1 && hCount < areaX2 && vCount >= areaY1 && vCount < areaY2, 0.U,   // Moving box area
                Mux(hCount < hDispWidth && vCount < vDispWidth, getBlue(hCount, vCount, btnMode0), 0.U)))

    greenReg := Mux(spValid === 1.U, spGreen,  // sprite
                Mux(hCount >= areaX1 && hCount < areaX2 && vCount >= areaY1 && vCount < areaY2, 0.U,   // Moving box area
                Mux(hCount < hDispWidth && vCount < vDispWidth, getGreen(hCount, vCount, btnMode0), 0.U)))
  }

  io.red   := redReg
  io.green := greenReg
  io.blue  := blueReg
}

/**
 * An object extending App to generate the Verilog code.
 */
object PmodVga extends App {
  val mode = args.headOption.getOrElse("fhd")
  val timing = VgaTiming.presets.getOrElse(mode, sys.error(s"unknown mode: $mode"))
  val layout = Layout.presets.getOrElse(mode, sys.error(s"unknown mode: $mode"))

  ChiselStage.emitSystemVerilogFile(
    new PmodVga(timing, layout),
    Array("--target-dir", s"generated/$mode"),
    Array("-disable-all-randomization", "-strip-debug-info")
  )
 }
